import javax.swing.*;
import java.awt.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.List;


public class ElevatorSimulation extends JFrame {

    static final int FLOORS = 10;
    static final int ELEVATORS = 3;
    static final int FLOOR_HEIGHT = 50;

    Dispatcher dispatcher;
    BuildingPanel panel;

    public ElevatorSimulation() {
        setTitle("Система управления лифтами");
        setSize(400, FLOORS * FLOOR_HEIGHT + 50);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        panel = new BuildingPanel();
        add(panel);

        dispatcher = new Dispatcher(panel);

        setVisible(true);

        new Thread(() -> {
            Random r = new Random();
            while (true) {
                int from = r.nextInt(FLOORS);
                int to;
                do {
                    to = r.nextInt(FLOORS);
                } while (to == from);

                dispatcher.addRequest(new Request(from, to));
                sleep(3000);
            }
        }).start();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ElevatorSimulation::new);
    }

    static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }


    enum Direction { UP, DOWN, IDLE }

    static class Request {
        final int from;
        final int to;

        Request(int from, int to) {
            this.from = from;
            this.to = to;
        }
    }

    static class Elevator implements Runnable {
        final int id;
        int currentFloor = 0;
        Direction direction = Direction.IDLE;
        boolean doorsOpen = false;

        final BlockingQueue<Integer> targets = new LinkedBlockingQueue<>();
        final BuildingPanel panel;

        Elevator(int id, BuildingPanel panel) {
            this.id = id;
            this.panel = panel;
        }

        void addTarget(int floor) {
            if (!targets.contains(floor)) {
                targets.offer(floor);
                log("Лифт " + id + " получил цель: " + floor);
            }
        }

        @Override
        public void run() {
            while (true) {
                try {
                    Integer target = targets.take();
                    moveTo(target);
                } catch (InterruptedException ignored) {}
            }
        }

        void moveTo(int target) {
            direction = target > currentFloor ? Direction.UP : Direction.DOWN;

            while (currentFloor != target) {
                sleep(800);
                currentFloor += direction == Direction.UP ? 1 : -1;
                panel.repaint();
            }

            arrive();
        }

        void arrive() {
            direction = Direction.IDLE;
            log("Лифт " + id + " прибыл на этаж " + currentFloor);
            doorsOpen = true;
            panel.repaint();

            sleep(1000); // двери открыты
            doorsOpen = false;
            panel.repaint();
        }
    }


    static class Dispatcher {
        final List<Elevator> elevators = new ArrayList<>();
        final BlockingQueue<Request> requests = new LinkedBlockingQueue<>();

        Dispatcher(BuildingPanel panel) {
            for (int i = 0; i < ELEVATORS; i++) {
                Elevator e = new Elevator(i, panel);
elevators.add(e);
                new Thread(e).start();
            }

                    new Thread(this::dispatchLoop).start();
        }

void addRequest(Request r) {
    log("Запрос: с " + r.from + " на " + r.to);
    requests.offer(r);
}

void dispatchLoop() {
    while (true) {
        try {
            Request r = requests.take();
            Elevator best = findBestElevator(r.from);
            best.addTarget(r.from);
            best.addTarget(r.to);
            log("Назначен лифт " + best.id);
        } catch (InterruptedException ignored) {}
    }
}

Elevator findBestElevator(int floor) {
    return elevators.stream()
            .min(Comparator.comparingInt(e -> Math.abs(e.currentFloor - floor)))
            .orElse(elevators.get(0));
}
    }


class BuildingPanel extends JPanel {

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        for (int i = 0; i < FLOORS; i++) {
            int y = getHeight() - (i + 1) * FLOOR_HEIGHT;
            g.drawLine(0, y, getWidth(), y);
            g.drawString("Этаж " + i, 5, y - 5);
        }

        for (int i = 0; i < dispatcher.elevators.size(); i++) {
            Elevator e = dispatcher.elevators.get(i);
            int x = 100 + i * 60;
            int y = getHeight() - (e.currentFloor + 1) * FLOOR_HEIGHT;

            g.setColor(e.doorsOpen ? Color.GREEN : Color.GRAY);
            g.fillRect(x, y, 40, FLOOR_HEIGHT - 5);
            g.setColor(Color.BLACK);
            g.drawRect(x, y, 40, FLOOR_HEIGHT - 5);
        }
    }
}

static synchronized void log(String msg) {
    System.out.println("[" + System.currentTimeMillis() % 100000 + "] " + msg);
}
}