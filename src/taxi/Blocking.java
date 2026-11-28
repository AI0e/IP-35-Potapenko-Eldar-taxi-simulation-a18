package taxi;

final class Blocking {
    private Blocking() {
    }

    static boolean b1(NetState s) {
        return s.kSum() == s.channels();
    }

    static boolean b2(NetState s) {
        return s.kSum() < s.channels();
    }

    static boolean b3(NetState s) {
        return s.l8() >= s.l8Max();
    }

    static boolean b4(NetState s) {
        return s.l8() < s.l8Max();
    }
}
