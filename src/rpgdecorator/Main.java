package rpgdecorator;

public class Main {
    public static void main(String[] args) {
        try {
            RpgServer server = new RpgServer(8080);
            server.start();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}