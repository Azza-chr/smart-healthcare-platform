export const APP_NAME = 'NabdhHealth';
export const APP_NAME_AR = 'نبض';

export default function Logo({ size = 44, text = true, light = false }) {
    const ink = light ? '#fff' : '#1b1747';
    return (
        <span style={{ display: 'inline-flex', alignItems: 'center', gap: '.7rem' }}>
            <svg width={size} height={size} viewBox="0 0 48 48" aria-hidden="true">
                <rect width="48" height="48" rx="14" fill={light ? 'rgba(255,255,255,.14)' : '#1b1747'} />
                <polyline points="15,35 15,13 33,35 33,13" fill="none" stroke="#fff"
                          strokeWidth="4" strokeLinecap="round" strokeLinejoin="round" />
                <circle cx="33" cy="13" r="4.2" fill="#ff6f91" />
            </svg>
            {text && (
                <span style={{ display: 'flex', flexDirection: 'column', lineHeight: 1.05 }}>
                    <span style={{ fontSize: size * 0.46, letterSpacing: '-.02em', color: ink, whiteSpace: 'nowrap' }}>
                        <b style={{ fontWeight: 800 }}>Nabdh</b>
                        <span style={{ fontWeight: 400 }}>Health</span>
                    </span>
                    <span dir="rtl" style={{
                        textAlign: 'left', fontWeight: 600, fontSize: size * 0.3,
                        color: light ? 'rgba(255,255,255,.7)' : '#77759a',
                    }}>
                        {APP_NAME_AR}
                    </span>
                </span>
            )}
        </span>
    );
}