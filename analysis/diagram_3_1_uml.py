import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import Rectangle

plt.rcParams["font.family"] = ["Times New Roman", "Liberation Serif", "DejaVu Serif"]
LH = 0.46
fig, ax = plt.subplots(figsize=(10.8, 8.4))
ax.set_xlim(0, 21); ax.set_ylim(-2.4, 16.4); ax.set_aspect("equal"); ax.axis("off")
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

cls("Params", 0.3, 15.9, 5.3,
    ["+operators: int", "+cars: int", "+queueMax: int", "+maxAttempts: int", "+arrivalMean: double",
     "+dialTime: double", "+retryPause: double", "+warmup: double", "+horizon: double", "+seed: long"],
    ["+copy(): Params"])
cls("TaxiModel", 7.6, 15.9, 6.0,
    ["-p: Params", "-rng: Rng", "-calendar: PriorityQueue<Event>", "-queue: ArrayDeque<Request>",
     "-busyOps: int", "-busyCars: int"],
    ["+run(): Results", "-handle(e: Event)", "-node1(r: Request)", "-node2(r: Request)", "-accept(r: Request)",
     "-startTrip(r: Request)", "-finishTrip(r: Request)", "-accumulate(to: double)"])
cls("Request", 15.6, 15.9, 5.1,
    ["~id: int", "~attempt: int", "~tFirst: double", "~tAccepted: double", "~tStarted: double",
     "~tDelivered: double", "~driveMin: double", "~rideMin: double", "~rideKm: double"], [])
cls("Event", 15.6, 9.4, 5.1, ["~time: double", "~tie: double", "~type: EventType", "~request: Request"],
    ["~compareTo(o: Event): int"], stereo="«record»")
cls("EventType", 15.6, 4.6, 5.1, ["ARRIVAL", "DIAL_END", "PAUSE_END", "TRIP_END"], [], stereo="«enumeration»")
cls("Rng", 0.3, 9.0, 5.3, ["-rnd: Random"],
    ["+next(): double", "+unif(d, s: double): double", "+erlang(mean: double, k: int): double", "+discrete(prob: double[]): int"])
cls("Results", 7.6, 6.4, 6.0,
    ["+newCalls, accepted, completed, lost: int", "+meanTotal, meanWait, pLoss: double",
     "+utilOperators, utilCars: double", "+meanQueue, revenue, profitPerDay: double", "+violations: int",
     "+times: double[], log: List<String>"], [])
cls("Experiments", 0.3, 4.3, 6.4, [],
    ["+replicate(base: Params, runs: int): Results[]", "+seedFor(base: long, i: int): long", "+mean(a), std(a), halfWidth(a): double"])
cls("Verification", 0.3, 0.4, 3.0, [], ["+main(args)"])
cls("Main", 3.7, 0.4, 3.0, [], ["+main(args)"])

def right(n): x, y, w, h = boxes[n]; return x + w
def left(n): return boxes[n][0]
def top(n): x, y, w, h = boxes[n]; return y + h
def bot(n): return boxes[n][1]
def cx(n): x, y, w, h = boxes[n]; return x + w / 2

edge("TaxiModel", "Params", [(left("TaxiModel"), 14.4), (right("Params"), 14.4)], "p", (6.6, 14.65))
edge("TaxiModel", "Rng", [(left("TaxiModel"), 8.3), (right("Rng"), 8.3)], "rng", (6.6, 8.55))
edge("TaxiModel", "Request", [(right("TaxiModel"), 14.4), (left("Request"), 14.4)], "queue", (14.6, 14.65))
edge("TaxiModel", "Event", [(right("TaxiModel"), 11.0), (left("Event"), 8.4)], "calendar", (14.6, 9.9))
edge("Event", "Request", [(cx("Event") + 1.2, top("Event")), (cx("Event") + 1.2, bot("Request"))], "request", (20.0, 9.9))
edge("Event", "EventType", [(cx("Event") - 1.2, bot("Event")), (cx("Event") - 1.2, top("EventType"))], "type", (cx("Event") - 2.0, 5.1))
edge("TaxiModel", "Results", [(cx("TaxiModel"), bot("TaxiModel")), (cx("TaxiModel"), top("Results"))], "«create»", (cx("TaxiModel"), 7.05), dashed=True)
edge("Experiments", "TaxiModel", [(right("Experiments"), 3.4), (6.95, 3.4), (6.95, 10.4), (left("TaxiModel"), 10.4)], None, None)
edge("Verification", "Experiments", [(1.8, top("Verification")), (1.8, bot("Experiments"))], None, None)
edge("Main", "TaxiModel", [(right("Main"), 0.0), (7.25, 0.0), (7.25, 11.0), (left("TaxiModel"), 11.0)], None, None)
fig.savefig("figures/rys_3_1_uml.png", dpi=220, bbox_inches="tight", facecolor="white")
print("ok")
