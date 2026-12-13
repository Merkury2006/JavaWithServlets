package vsu.cs.repository.impl.inmemory;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vsu.cs.AppContainer;
import vsu.cs.AppFactory;
import vsu.cs.domain.Car;
import vsu.cs.domain.Client;
import vsu.cs.domain.WorkOrder;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InMemoryConcurrencyTest {

    @Test
    @DisplayName("1000 параллельных create не теряют записи и не дублируют id")
    void concurrentCreates() throws Exception {
        AppContainer container = AppFactory.createInMemory();
        int threads = 20;
        int perThread = 50;
        int total = threads * perThread;

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();

        for (int threadIndex = 0; threadIndex < threads; threadIndex++) {
            int index = threadIndex;
            futures.add(pool.submit(() -> {
                start.await();
                for (int i = 0; i < perThread; i++) {
                    container.clientFacade.create(
                            "Клиент " + index + "-" + i,
                            "+7999000" + index + i,
                            "client" + index + "_" + i + "@mail.ru");
                }
                return null;
            }));
        }

        start.countDown();
        for (Future<?> future : futures) {
            future.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();

        List<Client> clients = container.clientFacade.getAll();
        assertEquals(total, clients.size());
        assertEquals(total, clients.stream().map(Client::getId).distinct().count());
    }

    @Test
    @DisplayName("Параллельное добавление позиций не теряет totalPrice")
    void concurrentItemAddsKeepTotalConsistent() throws Exception {
        AppContainer container = AppFactory.createInMemory();
        Client client = container.clientFacade.create("Иван", "+7", "i@m.ru");
        Car car = container.carFacade.create(client.getId(), "Lada", "Vesta", "А123ВС77", 2020);
        WorkOrder order = container.workOrderFacade.create(car.getId());

        int threads = 10;
        int perThread = 10;
        double price = 100.0;

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();

        for (int threadIndex = 0; threadIndex < threads; threadIndex++) {
            futures.add(pool.submit(() -> {
                start.await();
                for (int i = 0; i < perThread; i++) {
                    container.workOrderFacade.addItem(order.getId(), "Работа", price, 1);
                }
                return null;
            }));
        }

        start.countDown();
        for (Future<?> future : futures) {
            future.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertEquals(threads * perThread, container.workOrderFacade.getItems(order.getId()).size());
        assertEquals(threads * perThread * price,
                container.workOrderFacade.get(order.getId()).getTotalPrice(), 0.001);
    }
}
