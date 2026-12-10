package domain.ui.webstudio.components.editortabcomponents;

public final class DrawnRows {

    public static final String SCROLL = """
            (scroller, top) => new Promise(drawn => {
                const before = scroller.scrollTop;
                if (scroller.scrollHeight > scroller.clientHeight) {
                    scroller.scrollTop = top;
                }
                const covered = () => {
                    const box = scroller.getBoundingClientRect();
                    const rows = [...scroller.querySelectorAll('[data-index]')].map(row => row.getBoundingClientRect());
                    const atBottom = scroller.scrollTop + scroller.clientHeight >= scroller.scrollHeight - 1;
                    const atTop = scroller.scrollTop <= 0 && scroller.querySelector('[data-index="0"]') !== null;
                    return rows.length === 0 || ((atTop || Math.min(...rows.map(row => row.top)) <= box.top + 1)
                            && (atBottom || Math.max(...rows.map(row => row.bottom)) >= box.bottom - 1));
                };
                let frames = 0;
                const settle = () => {
                    frames++;
                    if (frames >= 2 && (covered() || frames > 120)) {
                        drawn(scroller.scrollTop !== before);
                    } else {
                        requestAnimationFrame(settle);
                    }
                };
                requestAnimationFrame(settle);
            })""";

    private DrawnRows() {
    }
}
