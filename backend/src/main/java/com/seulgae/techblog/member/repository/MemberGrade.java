package com.seulgae.techblog.member.repository;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * 회원 등급이다. DB 에는 1 일반, 2 운영자, 3 관리자의 SMALLINT 로 저장한다.
 *
 * @author seulgae
 * @version 1.0, 회원 등급 도입
 * @see Member
 */
public enum MemberGrade {
    MEMBER(1), OPERATOR(2), ADMIN(3);

    private final short code;

    MemberGrade(int code) {
        this.code = (short) code;
    }

    /**
     * DB 에 저장하는 등급 값을 반환한다.
     *
     * @return 등급 값(1~3)
     */
    public short code() {
        return code;
    }

    /**
     * 등급 값으로 등급을 찾는다.
     *
     * @param code 등급 값(1~3)
     * @return 해당 등급
     * @throws IllegalArgumentException 1~3 이 아닌 경우
     */
    public static MemberGrade of(int code) {
        for (MemberGrade grade : values()) {
            if (grade.code == code) {
                return grade;
            }
        }
        throw new IllegalArgumentException("알 수 없는 회원 등급: " + code);
    }

    /**
     * 등급을 SMALLINT 컬럼 값으로 바꾸는 JPA 변환기이다.
     *
     * @author seulgae
     * @version 1.0, 회원 등급 도입
     * @see MemberGrade
     */
    @Converter
    public static class JpaConverter implements AttributeConverter<MemberGrade, Short> {

        /** {@inheritDoc} */
        @Override
        public Short convertToDatabaseColumn(MemberGrade grade) {
            return grade == null ? null : grade.code();
        }

        /** {@inheritDoc} */
        @Override
        public MemberGrade convertToEntityAttribute(Short code) {
            return code == null ? null : MemberGrade.of(code);
        }
    }
}
