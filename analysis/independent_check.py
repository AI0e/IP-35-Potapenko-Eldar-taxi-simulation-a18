import csv, heapq, math, os, random, sys

def simulate(K, M, seed, warm=240.0, T=1440.0, qmax=10, tries=4, dial=0.5, pause=1.0):
    rnd = random.Random(seed)
    U = lambda: 1.0 - rnd.random()                       # (0; 1]
    dist, prob = [5, 8, 9, 11, 12, 20], [0.1, 0.2, 0.25, 0.17, 0.23, 0.05]
    def pick():
        r, c = rnd.random(), 0.0
        for d, p in zip(dist, prob):
            c += p
            if r < c: return d
        return dist[-1]
    end = warm + T
    ev, seq = [], 0
    def push(t, kind, c=None):
        nonlocal seq
        seq += 1
        heapq.heappush(ev, (t, seq, kind, c))
    ops = cars = 0
    queue = []
    calls = {}
    cid = 0
    last = 0.0
    area = [0.0, 0.0, 0.0]
    new = lost = done = 0
    sumT = rev = 0.0
    push(-1.5 * math.log(U() * U()), "arrival")

    def integrate(now):
        nonlocal last
        a, b = max(last, warm), min(now, end)
        if b > a:
            area[0] += ops * (b - a); area[1] += cars * (b - a); area[2] += len(queue) * (b - a)
        last = now

    def attempt(c, now):
        nonlocal ops, lost
        if ops < K:
            ops += 1
            push(now + dial, "dial_end", c)
        elif calls[c][0] < tries:
            push(now + pause, "retry", c)
        else:
            if now >= warm: lost += 1

    def start_trip(c, now):
        nonlocal cars
        cars += 1
        d = pick(); v1 = 30 + 10 * rnd.random()
        tp = 30 + 20 * rnd.random(); v2 = 30 + 10 * rnd.random()
        calls[c][2] = v2 * tp / 60.0
        push(now + 60.0 * d / v1 + tp, "trip_end", c)

    while ev and ev[0][0] <= end:
        now, _, kind, c = heapq.heappop(ev)
        integrate(now)
        if kind == "arrival":
            push(now - 1.5 * math.log(U() * U()), "arrival")
            cid += 1
            calls[cid] = [1, 0.0, 0.0]
            if now >= warm: new += 1
            attempt(cid, now)
        elif kind == "retry":
            calls[c][0] += 1
            attempt(c, now)
        elif kind == "dial_end":
            ops -= 1
            if len(queue) < qmax:
                calls[c][1] = now
                if cars < M: start_trip(c, now)
                else: queue.append(c)
            elif calls[c][0] < tries:
                push(now + pause, "retry", c)
            else:
                if now >= warm: lost += 1
        else:
            cars -= 1
            if now >= warm:
                done += 1; sumT += now - calls[c][1]; rev += 20 + 3 * calls[c][2]
            if queue: start_trip(queue.pop(0), now)
    integrate(end)
    return dict(T=sumT / done, loss=lost / new, uops=area[0] / (K * T), done=done, profit=rev * 1440 / T - 1000 * (K + M))

def mean_se(v):
    m = sum(v) / len(v)
    s = math.sqrt(sum((x - m) ** 2 for x in v) / (len(v) - 1))
    return m, s / math.sqrt(len(v))

if __name__ == "__main__":
    R = sys.argv[1] if len(sys.argv) > 1 else "results"
    ref = list(csv.DictReader(open(os.path.join(R, "proposals.csv"), encoding="utf-8")))
    runs = 400
    print(f"Незалежна реалізація (Python), {runs} прогонів на варіант; порівняння з Java (1280 прогонів)")
    print(f"{'K,M':8}{'величина':12}{'Python':>12}{'Java':>12}{'різниця/похибка':>18}  висновок")
    allok = True
    for row in ref:
        K, M = int(row["K"]), int(row["M"])
        res = [simulate(K, M, 1000 + i) for i in range(runs)]
        for key, name, jv, jse in [("T", "Tвик, хв", float(row["T"]), float(row["T_ci"]) / 1.96),
                                   ("loss", "Pвтр", float(row["P_loss"]), 0.0),
                                   ("uops", "Uоп", float(row["U_ops"]), 0.0),
                                   ("done", "Nвик", float(row["N_done"]), 0.0),
                                   ("profit", "Пр, грн", float(row["Profit"]), float(row["Profit_ci"]) / 1.96)]:
            m, se = mean_se([r[key] for r in res])
            tol = 3 * math.sqrt(se ** 2 + jse ** 2) if jse > 0 else 3 * se + 0.002 * abs(jv)
            ok = abs(m - jv) <= tol
            allok &= ok
            z = abs(m - jv) / math.sqrt(se ** 2 + jse ** 2) if jse > 0 else abs(m - jv) / max(se, 1e-12)
            print(f"{K},{M}".ljust(8) + name.ljust(12) + f"{m:12.4f}{jv:12.4f}{z:14.1f} σ  " + ("збігається" if ok else "РОЗБІЖНІСТЬ"))
    print("\nПІДСУМОК:", "обидві реалізації узгоджуються" if allok else "є розбіжності")