package com.seulgae.techblog.member.service;

import com.seulgae.techblog.member.dto.response.MemberResponseDTO;
import com.seulgae.techblog.member.repository.Member;

/**
 * 회원 엔티티를 응답 DTO 로 바꾼다.
 *
 * @author seulgae
 * @version 1.0, 회원 응답 조립 도입
 * @see MemberResponseDTO
 */
public final class MemberResponseAssembler {

    private MemberResponseAssembler() {
    }

    /**
     * 회원을 응답 DTO 로 바꾼다.
     *
     * @param member 회원
     * @return 회원 응답
     */
    public static MemberResponseDTO toResponse(Member member) {
        return MemberResponseDTO.builder()
                .id(member.getId())
                .username(member.getUsername())
                .name(member.getName())
                .grade(member.getGrade().code())
                .build();
    }
}
