package service;

import interfaces.freightTransport;
import model.CargoClass;
import model.Vehicle;
import model.freight.CarWithTrailer;
import model.freight.Trailer;
import model.freight.Truck;
import model.passenger.Bus;
import model.passenger.Car;

public class Checkpoint {
    private static final long INSPECTION_TIME_MS = 250;

    // Метод возвращает true, если транспорт может пройти пункт контроля.
    public synchronized Result pass(Vehicle vehicle) {
        int maxDimensions;
        int maxWeight;
        int maxSpeed;

        if (vehicle instanceof Car) {
            maxDimensions = 500;
            maxWeight = 3500;
            maxSpeed = 60;
        } else if (vehicle instanceof Truck) {
            maxDimensions = 1200;
            maxWeight = 12000;
            maxSpeed = 40;
        } else if (vehicle instanceof Bus) {
            maxDimensions = 1400;
            maxWeight = 18000;
            maxSpeed = 40;
        } else if (vehicle instanceof Trailer) {
            maxDimensions = 1600;
            maxWeight = 24000;
            maxSpeed = 30;
        } else if (vehicle instanceof CarWithTrailer) {
            maxDimensions = 1000;
            maxWeight = 7000;
            maxSpeed = 40;
        } else {
            return new Result(false, "Unknown vehicle type.");
        }

        if (vehicle.getDimensions() > maxDimensions) {
            return new Result(false, "Maximum dimensions exceeded: " + maxDimensions + " cm.");
        }

        if (vehicle.getWeight() > maxWeight) {
            return new Result(false, "Maximum weight exceeded: " + maxWeight + " kg.");
        }

        if (vehicle.getSpeed() > maxSpeed) {
            return new Result(false, "Maximum speed exceeded: " + maxSpeed + " km/h.");
        }

        if (vehicle.getCargoClass() != CargoClass.SAFE) {
            if (!(vehicle instanceof freightTransport)) {
                return new Result(false, "Only freight transport may carry this cargo class.");
            }

            freightTransport freightVehicle = (freightTransport) vehicle;
            if (!freightVehicle.canTransportCargo()) {
                return new Result(false, "This vehicle cannot transport this cargo class.");
            }
        }

        if ((vehicle.getCargoClass() == CargoClass.FLAMMABLE
                || vehicle.getCargoClass() == CargoClass.CHEMICALLY_DANGEROUS)
                && vehicle.getSpeed() > 30) {
            return new Result(false, "Dangerous cargo must pass at a speed of no more than 30 km/h.");
        }

        if (vehicle.getCargoClass() == CargoClass.EXPLOSIVE) {
            if (!(vehicle instanceof Truck || vehicle instanceof Trailer)) {
                return new Result(false, "Explosive cargo may only be transported by a truck or trailer.");
            }

            if (vehicle.getSpeed() > 20) {
                return new Result(false, "Explosive cargo must pass at a speed of no more than 20 km/h.");
            }
        }

        if (vehicle.getCargoClass() == CargoClass.SPECIAL_IMPORTANCE
                && vehicle.getSpeed() > 35) {
            return new Result(false, "Special-importance cargo must pass at a speed of no more than 35 km/h.");
        }

        if (vehicle instanceof freightTransport) {
            ((freightTransport) vehicle).checkFreight();
        }

        try {
            // The monitor is held for the entire inspection, so only one vehicle
            // can use this checkpoint at a time.
            Thread.sleep(INSPECTION_TIME_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new Result(false, "Inspection was interrupted.");
        }
        return new Result(true, "");
    }

    public static final class Result {
        private final boolean allowed;
        private final String reason;

        private Result(boolean allowed, String reason) {
            this.allowed = allowed;
            this.reason = reason;
        }

        public boolean isAllowed() {
            return allowed;
        }

        public String getReason() {
            return reason;
        }
    }
}

