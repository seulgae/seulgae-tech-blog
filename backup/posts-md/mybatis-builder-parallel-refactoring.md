---
title: 청구 목록 조회 10초 → 3초 이내 — 선택한 키를 IN 조건으로 넘겨 건별 반복 조회 줄이기
date: 2024-11-27
createdAt: 2024-11-27T00:00:00+09:00
tags: Java, Spring, MyBatis, MySQL, Performance
summary: Redis에 캐시한 사용자 권한으로 청구 그룹을 단계별로 내려가며 조회하는 화면에서, 청구 그룹·청구 상세 그룹·청구 세부 그룹을 고를 때마다 조회가 건별로 반복되어 10초 정도 걸렸다 — IN 조건 foreach 동적 쿼리와 병렬 스트림으로 3초 이내로 줄인 과정과 한계
category: spring-mybatis
---

클라우드 빌링 플랫폼 프로젝트에서 청구 목록을 조회하는 API가 10초 정도 걸리던 문제를 3초 이내로 줄였다. 수치는 API를 호출해 응답이 끝날 때까지 잰 값이다. 브라우저에서 화면을 그리는 시간은 포함하지 않지만, 응답이 빨라지면서 청구 목록 화면이 그려지기까지의 대기도 함께 줄었다.

이 조회는 [로그인 권한 캐시](/blog/redis-permission-cache-ttl)에서 시작한다. 로그인할 때 Redis에 담아 둔 사용자 권한이 이 글에서 다루는 조회의 입력이다.

## 배경 — 권한에서 청구 명단까지 내려가는 조회

화면은 로그인한 사용자의 권한에서 시작해 단계별로 내려가며 청구 명단을 보여 줬다.

```text
[부모]  사용자 권한 목록   Redis에서 권한 코드로 필터링한 권한을 화면에 표시
  → 선택 → [세부1] 청구 그룹        선택한 권한 키로 조회
  → 선택 → [세부2] 청구 상세 그룹   선택한 청구 그룹 키로 조회
  → 조회 → [세부3] 청구 세부 그룹   선택한 청구 상세 그룹 키로 조회 (최종 명단)
```

화면에는 부모 목록과 세부 목록 세 개가 차례로 표시된다. 각 단계는 앞 단계에서 선택한 키로 다음 목록을 조회한다. 단계마다 조회 대상과 컬럼이 달라 **쿼리를 단계별로 나눴고**, `IN` 조건에 넘기는 키도 단계마다 다르다. 청구 그룹 정보는 우리 DB(MySQL)에서 관리했다.

### AS-IS — DB에 적재한 1만 건으로는 정상이었다

처음에는 권한 목록을 우리 DB에 적재해 두고 조회했다. 개발 단계에서 권한 데이터 **1만 건 규모**로 권한 조회부터 이 청구 세부 조회까지 테스트했고, 응답 속도는 정상 범위 안이었다. 권한 키가 많지 않아 건별로 반복하는 구조의 비용이 드러나지 않았다.

요건이 바뀌어 권한 목록을 **외부 API에서 받게 되면서** 상황이 달라졌다. 권한 조회는 [로그인 권한 캐시](/blog/redis-permission-cache-ttl)로 따로 개선했고, 이 글은 그 권한 키로 내려가는 청구 목록 조회를 고친 사례다.

## 문제 — 단계마다 select가 건별로 반복됐다

권한을 다른 파트가 관리하는 OAuth 서버의 API(전체 권한 목록은 요건 문서 기준 수십만~100만 건)에서 받게 되면서 사용자가 가진 권한 키도 많아졌다. 그러자 청구 그룹을 고르면 청구 상세 그룹, 다시 고르면 청구 세부 그룹으로 이어지는 select → select → select 조회가 10초 정도 걸렸다. 조회 버튼을 누를 때마다 기다려야 하는 시간이었다.

원인은 조회 구조였다. 단계마다 앞에서 선택한 키 목록을 돌면서 **키마다 다음 목록을 하나씩 조회**했다. 흔히 N+1이라고 부르는 패턴이다. 아래는 구조를 보여 주는 단순화 예시이며 실제 소스가 아니다.

```java
// AS-IS — 선택한 키마다 쿼리를 한 번씩 반복 (세부3 · 청구 세부 그룹 예시)
public List<BillingSubGroupDTO> getSubGroups(List<Long> detailGroupIds) {
    List<BillingSubGroupDTO> result = new ArrayList<>();
    for (Long detailGroupId : detailGroupIds) {
        // 앞 쿼리가 끝나야 다음 쿼리가 출발한다
        result.addAll(billingDAO.selectSubGroups(detailGroupId));
    }
    return result;
}
```

병목은 `for`문의 계산이 아니라 **DB 왕복 횟수와 그 대기 시간이 직렬로 쌓이는 것**이었다. 선택한 키가 많을수록 쿼리 수가 그만큼 늘고, 대기 시간이 모두 더해져 10초 정도가 됐다.

## 왜 DB보다 애플리케이션을 먼저 손댔나

이전 프로젝트에서는 Oracle 실행계획을 보며 인덱스와 힌트로 튜닝한 경험이 있었다. 하지만 이 프로젝트의 DB는 **MySQL**이었고, 당시의 나는 MySQL의 실행계획 분석과 옵티마이저 동작에 익숙하지 않았다.

그래서 **로직 흐름을 직접 통제할 수 있는 애플리케이션 계층에서 호출 방식부터 바꾸자**고 판단했다. 호출 구조를 고친 것은 맞는 방향이었지만, 함께 `EXPLAIN`으로 풀 스캔 여부와 인덱스 상태를 봤어야 했다는 점은 아쉽다.

## 해결 — 선택한 키를 IN 조건으로 한 번에 넘기고, 병렬 스트림 적용

두 가지를 적용했다.

1. 단계별로 나눈 세 쿼리(청구 그룹·청구 상세 그룹·청구 세부 그룹) 모두에서, 앞 단계에서 선택한 키(권한 키 → 청구 그룹 키 → 청구 상세 그룹 키)를 `IN` 조건과 MyBatis `<foreach>` 동적 쿼리로 한 번에 넘겨, 건별로 반복하던 조회를 단계마다 한 번의 조회로 바꿨다. 아래 예시는 그중 청구 세부 그룹 조회다.
2. 조회 결과 처리에 **`parallelStream()`을 적용**했다.

첫 단계의 권한 키는 DB가 아니라 Redis에서 오고, 다음 단계의 키는 화면에서 선택한 값이다. 그래서 DB 안에서 `JOIN`으로 묶는 대신 애플리케이션이 키 목록을 넘기는 `IN` 조회가 맞는 선택이었다. 아래는 구조를 보여 주는 단순화 예시이며 실제 소스가 아니다.

```xml
<!-- 단계마다 쿼리를 나눴다: selectGroups(권한 키) → selectDetailGroups(청구 그룹 키) → selectSubGroups(청구 상세 그룹 키) -->
<!-- 선택한 키 목록을 foreach로 동적 구성 — 값은 #{}로 바인딩 -->
<select id="selectSubGroupsByDetailGroupIds" resultType="BillingSubGroupModel">
  SELECT detail_group_id, sub_group_id, sub_group_name, amount
    FROM billing_sub_group
   WHERE detail_group_id IN
     <foreach collection="detailGroupIds" item="id" open="(" separator="," close=")">
       #{id}
     </foreach>
</select>
```

```java
public List<BillingSubGroupDTO> getSubGroups(List<Long> detailGroupIds) {
    // 선택한 청구 상세 그룹 키 목록을 한 번에 넘겨 조회 (쿼리 1번)
    List<BillingSubGroupModel> rows = billingDAO.selectSubGroupsByDetailGroupIds(detailGroupIds);

    // 조회 결과의 DTO 변환에 병렬 스트림 적용
    return rows.parallelStream()
            .map(BillingSubGroupDTO::from)
            .toList();
}
```

### 병렬 스트림은 왜 쓰는가

병렬 스트림은 **서로 독립적인 작업을 여러 스레드에 나눠 동시에 처리**하는 도구다. 효과가 있는 경우는 두 가지다.

| 작업 성격 | 예 | 효과 |
| --- | --- | --- |
| CPU를 쓰는 작업 | 많은 건수를 DTO로 변환·그룹핑 | 코어 수 정도까지 단축 |
| 기다리는 작업(I/O) | DB·API 호출 여러 번 | 대기를 겹쳐 단축, 풀·커넥션 한도에 제한 |

반대로 데이터가 적거나, 쿼리 한 번이 시간을 거의 다 차지하거나, 작업이 순서·공유 상태에 의존하면 효과가 없다.

## 결과

```text
개선 전 : 약 10초
개선 후 : 3초 이내  (약 70% 단축)
```

이 청구 목록 조회의 값이며, 모든 API의 평균 개선율이 아니다. 로그인 권한 조회의 10분 이상 → 5초 이내 개선은 [권한 캐시 글](/blog/redis-permission-cache-ttl)에 따로 정리했다.

다만 **IN 조회로 쿼리 횟수를 줄인 효과와 병렬 스트림의 효과를 따로 나눠 잰 기록은 없다.** 구조상 큰 몫은 N+1을 없앤 IN 조회 쪽이라고 보지만, 개선 폭을 병렬 스트림만의 성과로 설명하지 않는다.

## 이 방식의 한계

1. **IN 목록의 크기:** 넘기는 키가 수천~수만 개로 커지면 SQL이 길어지고 파싱 비용과 `max_allowed_packet` 한도가 문제가 된다. 키가 많으면 1,000개 단위 같은 청크로 나눠야 한다.
2. **병렬 스트림의 공용 풀:** 병렬 스트림은 공용 `ForkJoinPool.commonPool()`을 쓰고, 풀 크기는 보통 CPU 코어 수 수준이다. 애플리케이션 전체가 이 풀을 함께 쓰므로, 무거운 작업을 넣으면 다른 병렬 작업까지 느려질 수 있다. 병렬 스트림 안에서 DB를 호출하면 커넥션 풀 경합도 생긴다.
3. **트랜잭션 전파 불가:** Spring의 `@Transactional`은 `ThreadLocal` 기반이라 병렬 스트림의 워커 스레드에는 트랜잭션이 전파되지 않는다. [Spring Transactional 문서](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/transaction/annotation/Transactional.html)

## 지금 다시 한다면

1. **명단은 페이징한다.** 화면에서 수만 건을 한 번에 볼 일은 없으니 `LIMIT`으로 필요한 만큼만 가져온다.
2. **IN 조회는 유지하되 청크로 나누고, 인덱스를 확인한다.** `perm_id`, `detail_group_id`에 인덱스를 두고 `EXPLAIN`으로 실제 접근 경로를 확인한다.
3. **병렬 스트림은 결과가 클 때의 가공에만 쓴다.** 결과가 작으면 일반 `stream()`으로 충분하고, DB 호출을 반복하는 곳에는 붙이지 않는다.
4. **권한 캐시 적재는 락과 임시 키로 보호한다.** 만료 직후 동시 로그인이 전체 목록 API를 여러 번 부르지 않게 하고, 적재 중 반쯤 찬 캐시를 읽지 않게 한다. 자세한 내용은 [로그인 권한 캐시 글](/blog/redis-permission-cache-ttl)에 정리했다.

*(당시 4명의 백엔드 개발자마다 제각각이던 조회 코드를 `ServiceImpl`·`Request/Response DTO`·`Model`·`Builder` 구조로 표준화해 공유한 과정은 [4인 백엔드 팀의 코드 리팩토링과 PDF 컨벤션 표준화 기록](/blog/backend-code-convention-standardization)에 따로 정리했다.)*

## 배운 점

- **데이터가 커지면 숨어 있던 왕복 비용이 드러난다.** 권한 데이터가 수십만~100만 건 규모(요건 문서 기준)로 커지면서 권한 키가 많아지자, 건별 조회의 대기가 쌓여 10초가 됐다. 운영 규모에 가까운 데이터로 검증해야 한다.
- **호출 횟수를 줄이는 것이 먼저고, 병렬화는 그다음이다.** 병렬 스트림은 대기를 겹치는 도구이지 쿼리를 줄이는 도구가 아니다.
- **키가 어디에 있느냐가 조회 방식을 정한다.** 키가 DB 밖(외부 API·Redis)에서 오면 `IN`, DB에 함께 있으면 `JOIN`이 자연스럽다.
