import interfaces.car_transport;
import model.CargoClass;
import model.Vehicle;
import model.freight.CarWithTrailer;
import model.freight.Trailer;
import model.freight.Truck;
import model.passenger.Bus;
import model.passenger.Car;
import service.Checkpoint;

import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        Vehicle[] vehicles = {
                new Car(470, 1800, 55, CargoClass.SAFE),
                new Car(520, 3000, 55, CargoClass.SAFE),
                new Truck(1100, 11000, 35, CargoClass.FLAMMABLE),
                new Bus(1300, 19000, 40, CargoClass.SAFE),
                new Trailer(1500, 23000, 25, CargoClass.EXPLOSIVE),
                new CarWithTrailer(950, 6000, 45, CargoClass.CHEMICALLY_DANGEROUS),
                new Truck(1000, 9000, 30, CargoClass.SPECIAL_IMPORTANCE)
        };

        Checkpoint checkpoint = new Checkpoint();
        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < vehicles.length; i++) {
            Thread thread = new Thread(new VehicleTask(vehicles[i], checkpoint),
                    "Vehicle-" + (i + 1));
            threads.add(thread);
            thread.start();
        }

        for (Thread thread : threads) {
            try {
                thread.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.err.println("Main thread was interrupted while waiting for inspections.");
                return;
            }
        }
    }

    private static final class VehicleTask implements Runnable {
        private final Vehicle vehicle;
        private final Checkpoint checkpoint;

        private VehicleTask(Vehicle vehicle, Checkpoint checkpoint) {
            this.vehicle = vehicle;
            this.checkpoint = checkpoint;
        }

        @Override
        public void run() {
            StringBuilder output = new StringBuilder();
            output.append('[').append(Thread.currentThread().getName()).append("] ")
                    .append(vehicle).append('\n');

            if (vehicle instanceof car_transport) {
                car_transport passengerVehicle = (car_transport) vehicle;
                output.append("Passenger capacity: ")
                        .append(passengerVehicle.getPassengerCapacity()).append('\n')
                        .append("Can carry 4 passengers: ")
                        .append(passengerVehicle.canCarryPassengers(4)).append('\n');
            }

            Checkpoint.Result result = checkpoint.pass(vehicle);
            if (result.isAllowed()) {
                output.append("Result: passage allowed.\n");
            } else {
                output.append("Result: passage denied. ").append(result.getReason()).append('\n');
            }
            output.append('\n');
            synchronized (System.out) {
                System.out.print(output);
            }
        }
    }
}
