package taxi;

final class Request {
    final int id;
    int attempt = 1;
    double tFirst;
    double tAccepted;
    double tStarted;
    double tDelivered;
    double driveMin;
    double rideMin;
    double rideKm;

    Request(int id) {
        this.id = id;
    }
}
