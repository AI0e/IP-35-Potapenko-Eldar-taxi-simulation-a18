import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import Rectangle

plt.rcParams["font.family"] = ["Times New Roman", "DejaVu Serif"]
LH = 0.46
fig, ax = plt.subplots(figsize=(10.8, 14.6))
ax.set_xlim(0, 21.6); ax.set_ylim(0.3, 30.0); ax.set_aspect("equal"); ax.axis("off")
boxes = {}

def cls(name, x, ytop, w, attrs, meths, stereo=None, fs=7.9):
    n_head = 2 if stereo else 1
    h_head = 0.5 + 0.42 * n_head
    h_attr = max(0.3, LH * len(attrs) + 0.15) if attrs else 0.3
    h_meth = max(0.3, LH * len(meths) + 0.15) if meths else 0.3
    h = h_head + h_attr + h_meth
    y = ytop - h
    ax.add_patch(Rectangle((x, y), w, h, fc="white", ec="black", lw=1.1, zorder=2))
    ax.plot([x, x + w], [y + h_meth, y + h_meth], color="black", lw=1.1, zorder=3)
    ax.plot([x, x + w], [y + h_meth + h_attr, y + h_meth + h_attr], color="black", lw=1.1, zorder=3)
    if stereo:
        ax.text(x + w / 2, ytop - 0.35, stereo, ha="center", va="center", fontsize=fs - 0.5, zorder=4)
        ax.text(x + w / 2, ytop - 0.78, name, ha="center", va="center", fontsize=fs + 0.8, fontweight="bold", zorder=4)
    else:
        ax.text(x + w / 2, ytop - 0.5, name, ha="center", va="center", fontsize=fs + 0.8, fontweight="bold", zorder=4)
    for i, a in enumerate(attrs):
        ax.text(x + 0.2, y + h_meth + h_attr - 0.12 - LH * (i + 0.5), a, ha="left", va="center", fontsize=fs, zorder=4)
    for i, m in enumerate(meths):
        ax.text(x + 0.2, y + h_meth - 0.12 - LH * (i + 0.5), m, ha="left", va="center", fontsize=fs, zorder=4)
    boxes[name] = (x, y, w, h)

def edge(a, b, pts, label=None, lp=None, head="open", dashed=False):
    ls = "--" if dashed else "-"
    for p, q in zip(pts[:-2], pts[1:-1]):
        ax.plot([p[0], q[0]], [p[1], q[1]], color="black", lw=1.0, ls=ls, zorder=1)
    ax.annotate("", xy=pts[-1], xytext=pts[-2],
                arrowprops=dict(arrowstyle="->", color="black", lw=1.0, ls=ls, shrinkA=0, shrinkB=0, mutation_scale=11), zorder=1)
    if label:
        ax.text(lp[0], lp[1], label, fontsize=8, ha="center", va="center",
                bbox=dict(fc="white", ec="none", pad=0.5), zorder=5)

cls("Params", 0.3, 29.4, 5.3,
    ["+operators: int", "+cars: int", "+queueMax: int", "+maxAttempts: int", "+arrivalMean: double",
     "+dialTime: double", "+retryPause: double", "+warmup: double", "+horizon: double", "+seed: long"],
    ["+copy(): Params"])
cls("TaxiModel", 7.6, 29.4, 6.0,
    ["-p: Params", "-rng: Rng", "-calendar: PriorityQueue<Event>", "-smo: Smo[]", "-fleet: Smo",
     "-nd: int", "-t: double"],
    ["+run(): Results", "-handle(e: Event)", "-serviceEnd(s: Smo, r: Request)",
     "-branchBeforeDial(k: int, r: Request)", "-branchAfterDial(k: int, r: Request)",
     "-toPauseOrLoss(k: int, r: Request)", "-state(): NetState", "-accept(r: Request)",
     "-startTrip(r: Request)", "-finishTrip(r: Request)", "-accumulate(to: double)"])
cls("Request", 15.3, 29.4, 5.8,
    ["~id: int", "~tFirst: double", "~tAccepted: double", "~tStarted: double",
     "~tDelivered: double", "~driveMin: double", "~rideMin: double", "~rideKm: double"], [])
cls("Event", 15.3, 22.6, 5.8, ["~time: double", "~tie: double", "~type: EventType", "~smo: int", "~request: Request"],
    ["~compareTo(o: Event): int"], stereo="«record»")
cls("EventType", 15.3, 16.6, 5.8, ["EXTERNAL_ARRIVAL", "SERVICE_END"], [], stereo="«enumeration»")
cls("Experiments", 15.3, 7.0, 5.8, [],
    ["+replicate(base: Params, runs: int): Results[]", "+seedFor(base: long, i: int): long", "+mean(a), std(a), halfWidth(a): double"])
cls("Results", 15.3, 12.6, 5.8,
    ["+newCalls, accepted, completed, lost: int", "+meanTotal, meanWait, pLoss: double",
     "+utilOperators, utilCars: double", "+meanQueue, revenue, profitPerDay: double", "+violations: int",
     "+times: double[], log: List<String>"], [])
cls("Verification", 15.3, 2.8, 2.7, [], ["+main(args)"])
cls("Main", 3.3, 11.0, 2.4, [], ["+main(args)"])
cls("Rng", 0.3, 22.7, 5.3, ["-rnd: Random"],
    ["+next(): double", "+unif(d, s: double): double", "+erlang(mean: double, k: int): double", "+discrete(prob: double[]): int"])
cls("Blocking", 0.3, 17.2, 5.3, [],
    ["~b1(s: NetState): boolean", "~b2(s: NetState): boolean", "~b3(s: NetState): boolean", "~b4(s: NetState): boolean"])
cls("Smo", 7.6, 17.9, 6.0,
    ["~id: int", "~kind: Kind", "~name: String", "~devices: int", "~queueMax: int", "~busy: int",
     "~queue: ArrayDeque<Request>"],
    ["~hasFreeDevice(): boolean", "~queueLength(): int"])
cls("Kind", 7.6, 10.4, 6.0, ["DIAL", "PAUSE", "FLEET"], [], stereo="«enumeration»")
cls("NetState", 7.6, 5.8, 6.0, ["~kSum: int", "~channels: int", "~l8: int", "~l8Max: int"], [], stereo="«record»")

def right(n): x, y, w, h = boxes[n]; return x + w
def left(n): return boxes[n][0]
def top(n): x, y, w, h = boxes[n]; return y + h
def bot(n): return boxes[n][1]
def cx(n): x, y, w, h = boxes[n]; return x + w / 2

tb = bot("TaxiModel")
edge("TaxiModel", "Params", [(left("TaxiModel"), 27.8), (right("Params"), 27.8)], "p", (6.6, 28.05))
edge("TaxiModel", "Rng", [(left("TaxiModel"), 21.8), (right("Rng"), 21.8)], "rng", (6.6, 22.05))
edge("TaxiModel", "Request", [(right("TaxiModel"), 27.8), (left("Request"), 27.8)], "запити", (14.45, 28.05))
edge("TaxiModel", "Event", [(right("TaxiModel"), 22.0), (left("Event"), 22.0)], "calendar", (14.45, 22.25))
edge("Event", "Request", [(cx("Event") + 1.2, top("Event")), (cx("Event") + 1.2, bot("Request"))], "request", (20.2, 23.5))
edge("Event", "EventType", [(cx("Event") - 1.2, bot("Event")), (cx("Event") - 1.2, top("EventType"))], "type", (cx("Event") - 2.0, 17.3))
edge("TaxiModel", "Smo", [(cx("TaxiModel"), tb), (cx("TaxiModel"), top("Smo"))], "smo[1..8], fleet", (cx("TaxiModel") + 0.0, (tb + top("Smo")) / 2))
edge("Smo", "Kind", [(cx("Smo"), bot("Smo")), (cx("Smo"), top("Kind"))], "kind", (cx("Smo") + 0.6, 11.4))
edge("TaxiModel", "Blocking", [(left("TaxiModel"), tb + 0.5), (6.4, tb + 0.5), (6.4, 15.6), (right("Blocking"), 15.6)], "«use»", (6.4, 17.5), dashed=True)
edge("Blocking", "NetState", [(cx("Blocking"), bot("Blocking")), (cx("Blocking"), 4.4), (left("NetState"), 4.4)], "«use»", (cx("Blocking"), 9.0), dashed=True)
edge("TaxiModel", "NetState", [(right("TaxiModel"), tb + 0.2), (14.0, tb + 0.2), (14.0, 3.4), (right("NetState"), 3.4)], "state()", (14.0, 11.0), dashed=True)
edge("TaxiModel", "Results", [(right("TaxiModel"), tb + 1.0), (14.7, tb + 1.0), (14.7, 10.0), (left("Results"), 10.0)], "«create»", (14.7, 15.0), dashed=True)
edge("Main", "TaxiModel", [(right("Main"), 10.1), (6.9, 10.1), (6.9, tb + 0.2), (left("TaxiModel"), tb + 0.2)], None, None)
edge("Experiments", "TaxiModel", [(left("Experiments"), 5.6), (14.35, 5.6), (14.35, tb + 0.6), (right("TaxiModel"), tb + 0.6)], None, None)
edge("Verification", "Experiments", [(cx("Verification"), top("Verification")), (cx("Verification"), bot("Experiments"))], None, None)
fig.savefig("figures/rys_3_1_uml.png", dpi=220, bbox_inches="tight", facecolor="white")
print("ok", tb)
