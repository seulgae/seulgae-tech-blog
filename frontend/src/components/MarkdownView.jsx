import ReactMarkdown from "react-markdown";
import remarkGfm from "remark-gfm";
import rehypeSlug from "rehype-slug";
import rehypeHighlight from "rehype-highlight";
import { Link } from "react-router-dom";
import remarkCallout from "./remarkCallout";
import remarkDetails from "./remarkDetails";

/** 사이트 안 링크(/로 시작)는 새로고침 없이 이동하고, 바깥 링크는 새 탭으로 엽니다. */
function MarkdownLink({ href = "", children, ...rest }) {
  if (href.startsWith("/")) return <Link to={href}>{children}</Link>;
  if (href.startsWith("#")) return <a href={href} {...rest}>{children}</a>;
  return <a href={href} target="_blank" rel="noreferrer noopener" {...rest}>{children}</a>;
}

/** markdown 본문. 제목에는 목차용 id 를 붙입니다. HTML 태그는 렌더링하지 않습니다. `> [!NOTE]` 인용은 콜아웃으로 그립니다. */
export default function MarkdownView({ source }) {
  return (
    <div className="markdown-body">
      <ReactMarkdown remarkPlugins={[remarkGfm, remarkCallout, remarkDetails]} rehypePlugins={[rehypeSlug, rehypeHighlight]}
        components={{ a: MarkdownLink }}>
        {source}
      </ReactMarkdown>
    </div>
  );
}
