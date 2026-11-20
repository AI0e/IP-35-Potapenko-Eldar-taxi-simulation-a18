import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import FancyBboxPatch, Polygon, Circle, Ellipse, Rectangle

plt.rcParams["font.family"] = ["Times New Roman", "Liberation Serif", "DejaVu Serif"]
plt.rcParams["mathtext.fontset"] = "stix"

LW = 1.1
OUT = "figures/"


def setup(w, h, xl, yl):
    fig, ax = plt.subplots(figsize=(w, h))
    ax.set_xlim(0, xl)
    ax.set_ylim(0, yl)
    ax.set_aspect("equal")
    ax.axis("off")
    return fig, ax


def box(ax, cx, cy, w, h, text, fs=10, fc="white", bold=False, rounded=True):
    st = "round,pad=0.02,rounding_size=0.12" if rounded else "square,pad=0"
    p = FancyBboxPatch((cx - w / 2, cy - h / 2), w, h, boxstyle=st,
                       fc=fc, ec="black", lw=LW, zorder=2)
    ax.add_patch(p)
    ax.text(cx, cy, text, ha="center", va="center", fontsize=fs,
            fontweight="bold" if bold else "normal", zorder=3, linespacing=1.15)


def diamond(ax, cx, cy, w, h, text="", fs=9, label_pos="above"):
    pts = [(cx, cy + h / 2), (cx + w / 2, cy), (cx, cy - h / 2), (cx - w / 2, cy)]
    ax.add_patch(Polygon(pts, closed=True, fc="white", ec="black", lw=LW, zorder=2))
    ax.plot([cx - 0.14, cx + 0.14], [cy - 0.14, cy + 0.14], color="black", lw=1.3, zorder=3)
    ax.plot([cx - 0.14, cx + 0.14], [cy + 0.14, cy - 0.14], color="black", lw=1.3, zorder=3)
    if text:
        if label_pos == "above":
            ax.text(cx, cy + h / 2 + 0.12, text, ha="center", va="bottom", fontsize=fs, linespacing=1.1)
        else:
            ax.text(cx, cy - h / 2 - 0.12, text, ha="center", va="top", fontsize=fs, linespacing=1.1)


def event(ax, cx, cy, r=0.22, kind="start"):
    lw = {"start": 1.1, "end": 2.6}[kind]
    ax.add_patch(Circle((cx, cy), r, fc="white", ec="black", lw=lw, zorder=2))
    if kind == "end_x":
        pass


def end_lost(ax, cx, cy, r=0.22):
    ax.add_patch(Circle((cx, cy), r, fc="white", ec="black", lw=2.4, zorder=2))
    d = r * 0.55
    ax.plot([cx - d, cx + d], [cy - d, cy + d], color="black", lw=1.6, zorder=3)
    ax.plot([cx - d, cx + d], [cy + d, cy - d], color="black", lw=1.6, zorder=3)


def arrow(ax, pts, label=None, lpos=None, fs=9, ha="center", dashed=False):
    ls = "--" if dashed else "-"
    for a, b in zip(pts[:-2], pts[1:-1]):
        ax.plot([a[0], b[0]], [a[1], b[1]], color="black", lw=LW, ls=ls, zorder=1,
                solid_capstyle="butt")
    a, b = pts[-2], pts[-1]
    ax.annotate("", xy=b, xytext=a,
                arrowprops=dict(arrowstyle="-|>", color="black", lw=LW, ls=ls,
                                shrinkA=0, shrinkB=0, mutation_scale=11), zorder=1)
    if label:
        ax.text(lpos[0], lpos[1], label, fontsize=fs, ha=ha, va="center", zorder=4,
                bbox=dict(fc="white", ec="none", pad=0.6))


def fig11():
    fig, ax = setup(10.8, 5.4, 18.4, 9.0)
    cy = 4.2
    top = cy + 0.95
    box(ax, 1.7, cy, 2.9, 1.9, "Абоненти\n(нові виклики)\nerl(3; 2,12) хв", fs=10.5)
    box(ax, 6.0, cy, 3.7, 1.9, "Телефонна підсистема\nK операторів (каналів)\nнабір 0,5 хв, без черги", fs=10.5)
    box(ax, 10.9, cy, 3.0, 1.9, "Черга замовлень\nдо 10 місць\nFIFO", fs=10.5)
    box(ax, 14.3, cy, 2.6, 1.9, "Автопарк\nM автомобілів", fs=10.5)
    ax.add_patch(Ellipse((17.2, cy), 1.9, 1.6, fc="white", ec="black", lw=LW, zorder=2))
    ax.text(17.2, cy, "Клієнт\nдоставлений", ha="center", va="center", fontsize=10, zorder=3)
    arrow(ax, [(3.15, cy), (4.15, cy)])
    arrow(ax, [(7.85, cy), (9.4, cy)], "прийнято", (8.62, cy + 0.32), fs=9)
    arrow(ax, [(12.4, cy), (13.0, cy)])
    arrow(ax, [(15.6, cy), (16.25, cy)])

    box(ax, 8.2, 7.6, 4.6, 1.2, "Пауза 1 хв\nповтор набору (не більше 4 спроб)", fs=10)
    arrow(ax, [(6.9, top), (6.9, 7.0)], "усі канали\nзайняті", (7.12, 5.95), fs=9, ha="left")
    arrow(ax, [(10.1, top), (10.1, 7.0)], "черга\nзаповнена", (10.32, 5.95), fs=9, ha="left")
    arrow(ax, [(5.9, 7.6), (4.6, 7.6), (4.6, top)], "повтор", (4.4, 6.1), fs=9, ha="right")

    ax.add_patch(Ellipse((6.0, 1.25), 3.4, 1.3, fc="white", ec="black", lw=LW, zorder=2))
    ax.text(6.0, 1.25, "Втрата абонента\n(4 невдалі спроби)", ha="center", va="center", fontsize=10, zorder=3)
    arrow(ax, [(6.0, cy - 0.95), (6.0, 1.9)])
    fig.savefig(OUT + "rys_1_1_struktura.png", dpi=220, bbox_inches="tight", facecolor="white")
    plt.close(fig)


def fig12():
    W = 18.4
    fig, ax = setup(10.8, 6.6, W + 0.2, 10.7)
    lanes = [("Абонент", 7.5, 10.5), ("Телефонні\nканали", 5.0, 7.5),
             ("Черга\nзамовлень", 2.5, 5.0), ("Автопарк", 0.0, 2.5)]
    ax.add_patch(Rectangle((0, 0), W, 10.5, fc="white", ec="black", lw=LW, zorder=0))
    for name, y0, y1 in lanes:
        ax.add_patch(Rectangle((0, y0), 0.9, y1 - y0, fc="#eeeeee", ec="black", lw=LW, zorder=1))
        ax.text(0.45, (y0 + y1) / 2, name, rotation=90, ha="center", va="center", fontsize=10.5)
        ax.plot([0, W], [y0, y0], color="black", lw=LW, zorder=1)

    event(ax, 2.0, 8.75)
    ax.text(2.0, 9.35, "Новий виклик\nerl(3; 2,12) хв", ha="center", va="bottom", fontsize=9)
    box(ax, 4.2, 8.75, 2.2, 1.0, "Набрати номер\n(спроба j)", fs=9.5)
    arrow(ax, [(2.22, 8.75), (3.1, 8.75)])
    diamond(ax, 10.6, 8.75, 1.0, 1.0)
    ax.text(10.6, 9.4, "j < 4?", ha="center", va="bottom", fontsize=9.5)
    box(ax, 14.4, 8.75, 2.2, 1.0, "Пауза 1 хв;\nj := j + 1", fs=9.5)
    arrow(ax, [(11.1, 8.75), (13.3, 8.75)], "так", (12.2, 8.97), fs=9)
    arrow(ax, [(14.4, 9.25), (14.4, 10.15), (4.2, 10.15), (4.2, 9.25)])
    end_lost(ax, 10.6, 7.85)
    arrow(ax, [(10.6, 8.25), (10.6, 8.07)])
    ax.text(10.78, 8.17, "ні", fontsize=9, ha="left", va="center")
    ax.text(10.95, 7.85, "Абонент втрачений", ha="left", va="center", fontsize=9)

    diamond(ax, 5.6, 6.25, 1.0, 1.0)
    ax.text(5.6, 5.62, "Є вільний\nканал?", ha="center", va="top", fontsize=9)
    arrow(ax, [(4.2, 8.25), (4.2, 6.25), (5.1, 6.25)])
    box(ax, 8.0, 6.25, 2.0, 1.0, "З’єднання з\nоператором\n(0,5 хв)", fs=9.5)
    arrow(ax, [(6.1, 6.25), (7.0, 6.25)], "так", (6.55, 6.47), fs=9)
    diamond(ax, 10.2, 6.25, 1.0, 1.0)
    ax.text(10.75, 6.25, "Черга\n< 10?", ha="left", va="center", fontsize=9)
    arrow(ax, [(9.0, 6.25), (9.7, 6.25)])

    ax.plot([5.6, 5.6], [6.75, 8.75], color="black", lw=LW, zorder=1)
    ax.plot([10.2, 10.2], [6.75, 8.75], color="black", lw=LW, zorder=1)
    arrow(ax, [(5.6, 8.75), (10.1, 8.75)])
    ax.text(5.8, 7.2, "ні", fontsize=9, ha="left", va="center")
    ax.text(10.0, 7.2, "ні", fontsize=9, ha="right", va="center")

    box(ax, 10.2, 3.75, 2.3, 1.1, "Стати в чергу\nзамовлень (FIFO)", fs=9.5)
    arrow(ax, [(10.2, 5.75), (10.2, 4.3)], "так", (10.45, 5.3), fs=9, ha="left")
    box(ax, 13.6, 3.75, 2.8, 1.1, "Очікувати вільний\nавтомобіль", fs=9.5)
    arrow(ax, [(11.35, 3.75), (12.2, 3.75)])

    box(ax, 13.0, 1.25, 2.3, 1.1, "Проїзд до клієнта\nt = 60·d / v", fs=9.5)
    arrow(ax, [(13.6, 3.2), (13.6, 1.8)])
    box(ax, 15.9, 1.25, 1.9, 1.1, "Поїздка\nз клієнтом\nunif(40; 10) хв", fs=9)
    arrow(ax, [(14.15, 1.25), (14.95, 1.25)])
    ax.add_patch(Circle((17.6, 1.25), 0.22, fc="white", ec="black", lw=2.6, zorder=2))
    arrow(ax, [(16.85, 1.25), (17.38, 1.25)])
    ax.text(18.2, 0.4, "Клієнта доставлено;\nдохід 20 + 3·км", ha="right", va="center", fontsize=8.5)
    fig.savefig(OUT + "rys_1_2_bpmn.png", dpi=220, bbox_inches="tight", facecolor="white")
    plt.close(fig)


def fig21():
    fig, ax = setup(10.8, 6.6, 16.2, 9.4)

    ax.add_patch(Ellipse((1.5, 4.3), 2.7, 1.7, fc="white", ec="black", lw=LW, zorder=2))
    ax.text(1.5, 4.3, "Надходження\nt = erl(3; 2,12) хв\nтип запиту j = 1", ha="center", va="center", fontsize=9.5, zorder=3)

    for x, n in ((3.9, "1"), (9.4, "2")):
        ax.add_patch(Circle((x, 4.3), 0.3, fc="white", ec="black", lw=LW, zorder=2))
        ax.text(x, 4.3, n, ha="center", va="center", fontsize=11, zorder=3)

    ax.add_patch(Rectangle((5.1, 3.3), 2.9, 2.0, fc="white", ec="black", lw=LW, zorder=2))
    ax.text(6.55, 5.05, "СМО1 «Оператори»", ha="center", va="center", fontsize=10, fontweight="bold", zorder=3)
    for i, x in enumerate((5.8, 6.55, 7.3)):
        ax.add_patch(Circle((x, 4.3), 0.25, fc="white", ec="black", lw=LW, zorder=3))
        ax.text(x, 4.3, ["D", "…", "D"][i], ha="center", va="center", fontsize=9, zorder=4)
    ax.text(6.55, 3.62, "m = K, t = 0,5 хв, max = 0", ha="center", va="center", fontsize=9, zorder=3)

    ax.add_patch(Rectangle((10.6, 3.1), 3.0, 2.4, fc="white", ec="black", lw=LW, zorder=2))
    ax.text(12.1, 5.25, "СМО3 «Автопарк»", ha="center", va="center", fontsize=10, fontweight="bold", zorder=3)
    for x in (10.85, 11.2, 11.55):
        ax.add_patch(Rectangle((x, 4.15), 0.3, 0.3, fc="white", ec="black", lw=LW, zorder=3))
    ax.text(11.4, 4.6, "max = 10", ha="center", va="bottom", fontsize=8.5, zorder=3)
    for x, t in ((12.5, "D"), (13.2, "D")):
        ax.add_patch(Circle((x, 4.3), 0.25, fc="white", ec="black", lw=LW, zorder=3))
        ax.text(x, 4.3, t, ha="center", va="center", fontsize=9, zorder=4)
    ax.text(12.85, 4.3, "", ha="center")
    ax.text(12.85, 4.75, "m = M", ha="center", va="center", fontsize=8.5, zorder=3)
    ax.text(12.1, 3.45, "t = tд + tп", ha="center", va="center", fontsize=9, zorder=3)

    ax.add_patch(Ellipse((15.2, 4.3), 1.9, 1.5, fc="white", ec="black", lw=LW, zorder=2))
    ax.text(15.2, 4.3, "Замовлення\nвиконано", ha="center", va="center", fontsize=9.5, zorder=3)

    ax.add_patch(Rectangle((5.1, 6.6), 2.9, 1.4, fc="white", ec="black", lw=LW, zorder=2))
    ax.text(6.55, 7.62, "СМО2 «Пауза»", ha="center", va="center", fontsize=10, fontweight="bold", zorder=3)
    ax.text(6.55, 7.05, "m = ∞, t = 1 хв, max = 0", ha="center", va="center", fontsize=9, zorder=3)

    ax.add_patch(Ellipse((6.55, 1.45), 2.9, 1.3, fc="white", ec="black", lw=LW, zorder=2))
    ax.text(6.55, 1.45, "Втрата абонента", ha="center", va="center", fontsize=9.5, zorder=3)

    arrow(ax, [(2.85, 4.3), (3.6, 4.3)])
    arrow(ax, [(4.2, 4.3), (5.1, 4.3)], "B1", (4.65, 4.55), fs=9)
    arrow(ax, [(8.0, 4.3), (9.1, 4.3)])
    arrow(ax, [(9.7, 4.3), (10.6, 4.3)], "B4", (10.15, 4.55), fs=9)
    arrow(ax, [(13.6, 4.3), (14.25, 4.3)])
    arrow(ax, [(3.9, 4.6), (3.9, 7.0), (5.1, 7.0)], "B2", (4.25, 5.7), fs=9)
    arrow(ax, [(9.4, 4.6), (9.4, 7.0), (8.0, 7.0)], "B5", (9.05, 5.7), fs=9)
    arrow(ax, [(5.1, 7.65), (2.95, 7.65), (2.95, 4.3)], None)
    ax.text(4.0, 7.85, "j := j + 1", ha="center", va="bottom", fontsize=9)
    arrow(ax, [(3.9, 4.0), (3.9, 1.45), (5.1, 1.45)], "B3", (4.25, 2.6), fs=9)
    arrow(ax, [(9.4, 4.0), (9.4, 1.45), (8.0, 1.45)], "B6", (9.05, 2.6), fs=9)
    ax.text(8.1, 0.25, "j – номер спроби (тип запиту); B1–B6 – умови блокування маршрутів (2.1)–(2.6)",
            ha="center", va="center", fontsize=9)
    fig.savefig(OUT + "rys_2_1_smo.png", dpi=220, bbox_inches="tight", facecolor="white")
    plt.close(fig)


fig11()
fig12()
fig21()
print("ok")
