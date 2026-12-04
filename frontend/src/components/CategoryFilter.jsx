/** 카테고리 칩. 그룹 이름을 앞에 두고 하위 카테고리를 버튼으로 보여 줍니다. */
export default function CategoryFilter({ groups, selected, onSelect }) {
  const total = groups.flatMap((g) => g.subs).reduce((sum, sub) => sum + sub.count, 0);
  return (
    <div className="category-filter" role="group" aria-label="카테고리">
      <button type="button" className={!selected ? "chip active" : "chip"} onClick={() => onSelect(null)}>
        전체 <span>{total}</span>
      </button>
      {groups.map((group) => group.subs.filter((sub) => sub.count > 0).map((sub) => (
        <button key={sub.id} type="button" title={group.groupLabel}
          className={selected === sub.id ? "chip active" : "chip"} onClick={() => onSelect(sub.id)}>
          {sub.label} <span>{sub.count}</span>
        </button>
      )))}
    </div>
  );
}
