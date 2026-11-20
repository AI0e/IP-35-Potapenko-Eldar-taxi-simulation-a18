import csv, math, os, sys
import numpy as np
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from scipy import stats

R = sys.argv[1] if len(sys.argv) > 1 else "results"
F = sys.argv[2] if len(sys.argv) > 2 else "figures"
os.makedirs(F, exist_ok=True)
plt.rcParams.update({"font.family": ["Times New Roman", "DejaVu Serif"], "font.size": 10.5,
                     "axes.grid": True, "grid.alpha": 0.3, "axes.linewidth": 0.9})
BW = ["black", "#555555", "#999999", "#222222", "#777777"]
LS = ["-", "--", "-.", ":", (0, (5, 1))]
num_lines = []
def say(s=""):
    print(s); num_lines.append(s)
def load(name, delim=","):
    with open(os.path.join(R, name), encoding="utf-8") as f:
        return list(csv.DictReader(f, delimiter=delim))
from decimal import Decimal, ROUND_HALF_UP
def rnd(x, d):
    return Decimal(repr(float(x))).quantize(Decimal(1).scaleb(-d), rounding=ROUND_HALF_UP)
def comma(x, d):
    return f"{rnd(x, d):.{d}f}".replace(".", ",")
def thou(x):
    return f"{int(rnd(x, 0)):,}".replace(",", " ")

rows = load("transient_runs.csv")
t = np.array([float(r["t"]) for r in rows])
def spread(r, pref):
    v = [float(r[f"{pref}{i}"]) for i in range(1, 6)]
    return max(v) - min(v)
say("== 4.2 Перехідний період ==")
for eps_T, eps_Q in [(5, 0.5), (3, 0.3), (2, 0.2)]:
    Tst = None
    for k, r in enumerate(rows):
        ok = all(spread(x, "T") < eps_T and spread(x, "Q") < eps_Q for x in rows[k:]
                 if not any(math.isnan(float(x[f"T{i}"])) for i in range(1, 6)))
        if ok:
            Tst = r["t"]; break
    say(f"умова (4.2) при epsT = {eps_T}, epsL = {eps_Q}: T = {Tst} хв")
ens = load("transient_ensemble.csv")
mt = np.array([float(r["meanT"]) for r in ens]); mq = np.array([float(r["meanQ"]) for r in ens])
say("середній час виконання за першими годинами: " + ", ".join(comma(x, 1) for x in mt[:5]))
say("середня довжина черги за першими годинами: " + ", ".join(comma(x, 2) for x in mq[:5]))
say(f"сталі значення (години 5–24): Tвик = {comma(mt[4:24].mean(), 1)}, Lср = {comma(mq[4:24].mean(), 2)}; діапазон Tвик у годинах 4–24: {comma(mt[3:24].min(), 1)}…{comma(mt[3:24].max(), 1)}")

fig, ax = plt.subplots(1, 2, figsize=(9.2, 3.5))
for i in range(1, 6):
    T = np.array([float(r[f"T{i}"]) for r in rows]); Q = np.array([float(r[f"Q{i}"]) for r in rows])
    ax[0].plot(t, T, color=BW[i - 1], ls=LS[i - 1], lw=1.1, label=f"прогін {i}")
    ax[1].plot(t, Q, color=BW[i - 1], ls=LS[i - 1], lw=1.1)
for a in ax:
    a.axvline(240, color="black", lw=0.9); a.axvline(600, color="black", lw=0.9, ls=(0, (1, 2)))
    a.set_xlim(0, 2400); a.set_xlabel("Модельний час t, хв")
ax[0].set_ylim(85, 135); ax[0].set_ylabel("Середній час виконання замовлення, хв"); ax[0].legend(fontsize=8.5, loc="lower right")
ax[1].set_ylim(0, 11); ax[1].set_ylabel("Середня довжина черги замовлень, шт.")
ax[0].text(250, 131, "Tпп = 240", fontsize=8.5); ax[0].text(610, 131, "T = 600", fontsize=8.5)
ax[0].set_title("а)", loc="left", fontsize=10); ax[1].set_title("б)", loc="left", fontsize=10)
fig.tight_layout(); fig.savefig(os.path.join(F, "rys_4_1_probni_prohony.png"), dpi=220, facecolor="white"); plt.close(fig)

ts = np.array([float(r["t_start"]) for r in ens])
fig, ax = plt.subplots(1, 2, figsize=(9.2, 3.4)); k = 24
ax[0].plot(ts[:k] + 30, mt[:k], "ko-", ms=3.5, lw=1); ax[0].axhline(mt[4:24].mean(), color="#555", ls="--", lw=0.9); ax[0].axvline(240, color="black", lw=0.9)
ax[1].plot(ts[:k] + 30, mq[:k], "ko-", ms=3.5, lw=1); ax[1].axhline(mq[4:24].mean(), color="#555", ls="--", lw=0.9); ax[1].axvline(240, color="black", lw=0.9)
for a in ax: a.set_xlabel("Модельний час t, хв"); a.set_xlim(0, 1440)
ax[0].set_ylabel("Середній час виконання замовлення, хв"); ax[1].set_ylabel("Середня довжина черги замовлень, шт.")
ax[0].set_title("а)", loc="left", fontsize=10); ax[1].set_title("б)", loc="left", fontsize=10)
fig.tight_layout(); fig.savefig(os.path.join(F, "rys_4_2_ansambl.png"), dpi=220, facecolor="white"); plt.close(fig)

if os.path.exists(os.path.join(R, "pilot.csv")):
    p = load("pilot.csv")[0]
    sT, sP = float(p["sigma_T"]), float(p["sigma_Profit"])
    say(); say("== 4.3 Кількість прогонів ==")
    say(f"sigma(Tвик) = {comma(sT, 2)} хв, sigma(Пр) = {comma(sP, 0)} грн; p = 20 sigma^2/eps^2: 20 / 80 / 320 / 1280 при eps = sigma, sigma/2, sigma/4, sigma/8")

x = np.loadtxt(os.path.join(R, "task1_sample.csv"), skiprows=1)
n = len(x); m, s = x.mean(), x.std(ddof=1)
say(); say("== 4.4 Ідентифікація закону розподілу ==")
say(f"n = {n}, середнє {comma(m, 2)}, s = {comma(s, 2)}, асиметрія {comma(stats.skew(x), 2)}, ексцес {comma(stats.kurtosis(x), 2)}")
say(f"квантилі 5 % / 50 % / 95 %: {comma(np.percentile(x, 5), 1)} / {comma(np.percentile(x, 50), 1)} / {comma(np.percentile(x, 95), 1)}; мін {comma(x.min(), 1)}, макс {comma(x.max(), 1)}")
say(f"інтервал для 0,9: {comma(m - 1.645 * s, 1)} … {comma(m + 1.645 * s, 1)}")
def chi2_test(cdf, nparams, bins=20):
    grid = np.linspace(x.min() - 50, x.max() + 100, 200001)
    edges = np.interp(np.linspace(0, 1, bins + 1)[1:-1], cdf(grid), grid)
    obs, _ = np.histogram(x, bins=np.concatenate([[-np.inf], edges, [np.inf]]))
    chi = ((obs - n / bins) ** 2 / (n / bins)).sum(); df = bins - 1 - nparams
    return chi, df, stats.chi2.ppf(0.95, df), 1 - stats.chi2.cdf(chi, df)
res = {"normal": chi2_test(lambda g: stats.norm.cdf(g, m, s), 2)}
a, loc, sc = stats.gamma.fit(x); res["gamma"] = chi2_test(lambda g: stats.gamma.cdf(g, a, loc, sc), 3)
sg, l2, s2 = stats.lognorm.fit(x); res["lognorm"] = chi2_test(lambda g: stats.lognorm.cdf(g, sg, l2, s2), 3)
for name, (chi, df, crit, pv) in res.items():
    say(f"{name}: chi2 = {comma(chi, 2)}, ступенів свободи {df}, критичне {comma(crit, 2)}, p = {comma(pv, 3)} -> {'не відхилено' if chi < crit else 'ВІДХИЛЕНО'}")
fig, ax = plt.subplots(figsize=(6.4, 3.5))
ax.hist(x, bins=np.arange(np.floor(x.min() / 5) * 5, x.max() + 5, 5), color="#bbbbbb", edgecolor="black", lw=0.8, label="спостереження")
g = np.linspace(x.min() - 5, x.max() + 5, 400)
ax.plot(g, n * 5 * stats.norm.pdf(g, m, s), "k-", lw=1.4, label=f"нормальний закон N({comma(m, 1)}; {comma(s, 1)}²)")
ax.set_xlabel("Час виконання замовлення, хв"); ax.set_ylabel("Кількість спостережень"); ax.legend(fontsize=9)
fig.tight_layout(); fig.savefig(os.path.join(F, "rys_4_3_histohrama.png"), dpi=220, facecolor="white"); plt.close(fig)

t2 = load("task2_k_plus_m_15.csv")
K = np.array([int(r["K"]) for r in t2]); T = np.array([float(r["T"]) for r in t2]); sd = np.array([float(r["T_sd"]) for r in t2])
PL = np.array([float(r["P_loss"]) for r in t2])
best = t2[int(np.argmin(T))]
say(); say("== 4.5 K + M = 15 ==")
say(f"мінімум Tвик: K = {best['K']}, M = {best['M']}, Tвик = {comma(float(best['T']), 2)} хв")
fig, ax = plt.subplots(1, 2, figsize=(9.2, 3.4))
ax[0].errorbar(K, T, yerr=sd / 2, fmt="ko-", ms=4, lw=1, capsize=2.5); ax[0].set_yscale("log")
from matplotlib.ticker import ScalarFormatter, NullFormatter
ax[0].set_yticks([100, 150, 200, 300, 400, 600]); ax[0].yaxis.set_major_formatter(ScalarFormatter()); ax[0].yaxis.set_minor_formatter(NullFormatter())
ax[0].set_xlabel("Кількість операторів K (M = 15 − K)"); ax[0].set_ylabel("Середній час виконання Tвик, хв"); ax[0].set_xticks(K)
ax[1].plot(K, PL, "ks-", ms=4, lw=1); ax[1].set_xlabel("Кількість операторів K (M = 15 − K)"); ax[1].set_ylabel("Імовірність втрати абонента Pвтр")
ax[1].set_xticks(K); ax[1].set_ylim(0, 1)
ax[0].set_title("а)", loc="left", fontsize=10); ax[1].set_title("б)", loc="left", fontsize=10)
fig.tight_layout(); fig.savefig(os.path.join(F, "rys_4_4_rozpodil_15.png"), dpi=220, facecolor="white"); plt.close(fig)

grid = load("task3_grid.csv"); ref = load("task3_refine.csv")
bestref = max(ref, key=lambda r: float(r["Profit"]))
say(); say("== 4.6 Прибуток ==")
say(f"максимум після уточнення: K = {bestref['K']}, M = {bestref['M']}, Пр = {thou(float(bestref['Profit']))} грн, СКВ {comma(float(bestref['Profit_sd']), 0)}")
say(f"аналітична оцінка M за ρт = 1: λ·Tз = 57,23/3 = {comma(57.2264 / 3, 2)}")
fig, ax = plt.subplots(figsize=(6.8, 4.2))
for i, kk in enumerate([1, 2, 3, 5]):
    rr = [r for r in grid if int(r["K"]) == kk]
    ax.plot([int(r["M"]) for r in rr], [float(r["Profit"]) / 1000 for r in rr], color=BW[i], ls=LS[i], lw=1.2, label=f"K = {kk}")
r1 = [r for r in ref if int(r["K"]) == 1]
ax.plot([int(r["M"]) for r in r1], [float(r["Profit"]) / 1000 for r in r1], "ko", ms=3.5, label="K = 1, уточнення (p = 1280)")
ax.annotate(f"максимум: K = {bestref['K']}, M = {bestref['M']}\n{comma(float(bestref['Profit']) / 1000, 1)} тис. грн",
            xy=(int(bestref["M"]) + 0.3, float(bestref["Profit"]) / 1000), xytext=(27, 19.5), arrowprops=dict(arrowstyle="->", lw=0.9), fontsize=9)
ax.set_xlabel("Кількість автомобілів M"); ax.set_ylabel("Прибуток служби за добу, тис. грн"); ax.set_xlim(0, 45)
ax.legend(fontsize=8.5, loc="upper center", bbox_to_anchor=(0.5, -0.17), ncol=3, frameon=False)
fig.tight_layout(); fig.savefig(os.path.join(F, "rys_4_5_prybutok.png"), dpi=220, facecolor="white", bbox_inches="tight"); plt.close(fig)

out = []
def table(title, header, rows_):
    out.append(title); out.append("\t".join(header))
    for r in rows_: out.append("\t".join(r))
    out.append("")
sm = load("task1_summary.csv", ";")
DEC = {"Tвик, хв": (2, 2, 2), "Tоч, хв": (2, 2, 2), "Pвтр": (4, 4, 4), "Uоп": (4, 4, 4), "Uт": (4, 4, 4), "Lср, шт.": (2, 3, 3),
       "Nвик за добу": (2, 2, 2), "Пр, грн/добу": (0, 0, 0), "Час від першої спроби, хв": (2, 2, 2)}
table("Таблиця 4.2", ["Характеристика", "Середнє", "σ одного прогону", "ε = σ/2"],
      [[r["name"], comma(float(r["mean"]), DEC.get(r["name"], (2, 3, 3))[0]), comma(float(r["sigma"]), DEC.get(r["name"], (2, 3, 3))[1]),
        comma(float(r["eps"]), DEC.get(r["name"], (2, 3, 3))[2])] for r in sm])
table("Таблиця 4.3", ["K", "M", "Tвик, хв", "ε, хв", "Pвтр", "Uоп"],
      [[r["K"], r["M"], comma(float(r["T"]), 2), comma(float(r["T_sd"]) / 2, 2), comma(float(r["P_loss"]), 3), comma(float(r["U_ops"]), 3)] for r in t2])
sel = [r for r in ref if (r["K"] == "1" and 17 <= int(r["M"]) <= 21) or (r["K"] == "2" and r["M"] in ("19", "20"))]
table("Таблиця 4.4", ["K", "M", "Пр, грн/добу", "ДІ, грн", "Tвик, хв", "Pвтр", "Uт"],
      [[r["K"], r["M"], thou(float(r["Profit"])), "±" + str(round(1.96 * float(r["Profit_sd"]) / math.sqrt(1280))), comma(float(r["T"]), 2),
        comma(float(r["P_loss"]), 3), comma(float(r["U_cars"]), 3)] for r in sel])
if os.path.exists(os.path.join(R, "proposals.csv")):
    pr = load("proposals.csv")
    names = ["Базовий", "П1", "П2", "П2′"]
    table("Таблиця 5.1", ["Показник"] + [f"{names[i]} (K = {r['K']}, M = {r['M']})" for i, r in enumerate(pr)], [
        ["Кількість працівників"] + [r["staff"] for r in pr],
        ["Tвик, хв"] + [comma(float(r["T"]), 1) + " ± " + comma(float(r["T_ci"]), 1) for r in pr],
        ["Tоч, хв"] + [comma(float(r["T_wait"]), 1) for r in pr],
        ["Pвтр"] + [comma(float(r["P_loss"]), 3) for r in pr],
        ["Uоп"] + [comma(float(r["U_ops"]), 3) for r in pr],
        ["Uт"] + [comma(float(r["U_cars"]), 3) for r in pr],
        ["Lср"] + [comma(float(r["L_mean"]), 2) for r in pr],
        ["Nвик за добу"] + [comma(float(r["N_done"]), 0) for r in pr],
        ["Пр, грн/добу"] + [thou(float(r["Profit"])) + " ± " + thou(float(r["Profit_ci"])) for r in pr]])
table("Таблиця Г.1", ["K", "M", "Tвик, хв", "ε, хв", "Tоч, хв", "Pвтр", "Uоп", "Uт", "Lср", "Nвик", "Пр, грн"],
      [[r["K"], r["M"], comma(float(r["T"]), 2), comma(float(r["T_sd"]) / 2, 2), comma(float(r["T_wait"]), 2), comma(float(r["P_loss"]), 3),
        comma(float(r["U_ops"]), 3), comma(float(r["U_cars"]), 3), comma(float(r["L_mean"]), 2), comma(float(r["N_done"]), 1), thou(float(r["Profit"]))] for r in t2])
table("Таблиця Г.2", ["K", "M", "Пр, грн", "ДІ, грн", "Tвик, хв", "Pвтр", "Uт", "Uоп", "Nвик"],
      [[r["K"], r["M"], thou(float(r["Profit"])), "±" + str(round(1.96 * float(r["Profit_sd"]) / math.sqrt(1280))), comma(float(r["T"]), 2),
        comma(float(r["P_loss"]), 3), comma(float(r["U_cars"]), 3), comma(float(r["U_ops"]), 3), comma(float(r["N_done"]), 1)] for r in ref])
d = {(int(r["K"]), int(r["M"])): float(r["Profit"]) / 1000 for r in grid}
table("Таблиця Г.3", ["M \\ K"] + [str(k) for k in range(1, 11)],
      [[str(mm)] + [comma(d[(k, mm)], 1) for k in range(1, 11)] for mm in range(1, 46)])
table("Таблиця Г.4", ["Година", "Tвик, хв", "Кількість замовлень", "Lср"],
      [[str(i + 1), comma(float(r["meanT"]), 1), r["count"], comma(float(r["meanQ"]), 2)] for i, r in enumerate(ens[:24])])
with open(os.path.join(R, "tables_for_word.txt"), "w", encoding="utf-8") as f: f.write("\n".join(out))
with open(os.path.join(R, "numbers_for_text.txt"), "w", encoding="utf-8") as f: f.write("\n".join(num_lines))
print("\nГотово: рисунки у", F, "; таблиці та числа у", R)
