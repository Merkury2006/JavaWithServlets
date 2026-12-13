package vsu.cs.service;

import vsu.cs.domain.Car;
import vsu.cs.exception.EntityNotFoundException;
import vsu.cs.repository.CarRepository;
import vsu.cs.repository.ClientRepository;
import vsu.cs.utils.Validator;

import java.util.List;

public class CarService {
    private final CarRepository carRepository;
    private final ClientRepository clientRepository;

    public CarService(CarRepository carRepo, ClientRepository clientRepo) {
        this.carRepository = carRepo;
        this.clientRepository = clientRepo;
    }

    public Car createCar(Long clientId, String brand, String model, String plateNumber, int year) {
        if (!clientRepository.existsById(clientId)) {
            throw new EntityNotFoundException("Client not found: " + clientId);
        }
        Validator.requireNotBlank(brand, "Car brand");
        Validator.requireNotBlank(model, "Car model");
        Validator.requireYearInRange(year, "Car year");

        return carRepository.save(new Car(clientId, brand, model, plateNumber, year));
    }

    public synchronized Car updateCar(Long id, String brand, String model, String plateNumber, int year) {
        Car car = carRepository.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Car not found: " + id)
        );

        Validator.requireNotBlank(brand, "Car brand");
        Validator.requireNotBlank(model, "Car model");
        Validator.requireYearInRange(year, "Car year");

        car.setBrand(brand);
        car.setModel(model);
        car.setPlateNumber(plateNumber);
        car.setYear(year);

        return carRepository.save(car);
    }

    public List<Car> getCarsByClient(Long clientId) {
        if (!clientRepository.existsById(clientId)) {
            throw new EntityNotFoundException("Client not found: " + clientId);
        }
        return carRepository.findByClientId(clientId);
    }

    public List<Car> getAllCars() {
        return carRepository.findAll();
    }

    public Car getCar(Long id) {
        return carRepository.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Car not found: " + id)
        );
    }

    public void deleteCar(Long id) {
        if (!carRepository.deleteById(id)) {
            throw new EntityNotFoundException("Car not found: " + id);
        }
    }
}
