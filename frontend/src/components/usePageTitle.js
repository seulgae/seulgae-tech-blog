import { useEffect } from "react";

export const SITE_NAME = "seulgae.log";

/** 브라우저 탭 제목을 "화면 제목 · seulgae.log" 로 맞춥니다. title 이 없으면 사이트 이름만 씁니다. */
export default function usePageTitle(title) {
  useEffect(() => {
    document.title = title ? `${title} · ${SITE_NAME}` : SITE_NAME;
  }, [title]);
}
