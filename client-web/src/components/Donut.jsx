export default function Donut({ data, size = 170 }) {
    const total = data.reduce((s, d) => s + d.value, 0) || 1;
    const r = 40;
    const c = 2 * Math.PI * r;
    let offset = 0;

    return (
        <div className="donut">
            <svg width={size} height={size} viewBox="0 0 100 100">
                <circle cx="50" cy="50" r={r} fill="none" stroke="#eceaf6" strokeWidth="16" />
                {data.map((d) => {
                    const len = (d.value / total) * c;
                    const el = (
                        <circle
                            key={d.label}
                            cx="50" cy="50" r={r}
                            fill="none"
                            stroke={d.color}
                            strokeWidth="16"
                            strokeDasharray={`${len} ${c - len}`}
                            strokeDashoffset={-offset}
                            transform="rotate(-90 50 50)"
                        />
                    );
                    offset += len;
                    return el;
                })}
                <text x="50" y="48" textAnchor="middle" fontSize="16" fontWeight="800" fill="#1b1747">{total}</text>
                <text x="50" y="60" textAnchor="middle" fontSize="6" fill="#77759a">patients</text>
            </svg>
            <ul>
                {data.map((d) => (
                    <li key={d.label}>
                        <i style={{ background: d.color }} />
                        {d.label}
                        <b>{d.value}</b>
                    </li>
                ))}
            </ul>
        </div>
    );
}