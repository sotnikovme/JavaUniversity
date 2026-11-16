class PingPong extends Thread {
    int a;
    int b;
    int delay; 
    PingPong(int aI, int bI, int delayTime) {
        // word = whatToSay;
        a = aI;
        b = bI;
        delay = delayTime;
    }


    public void run() {
        try {

            sleep(delay);
            System.out.println(a + b);
        }
        catch (InterruptedException e) {
            return;
        }
    }

    public static void main(String[] args) {
        // new PingPong("ping",  33).start();
        // new PingPong("PONG", 100).start();   
        new PingPong(1000, 700, 1000).start();
        new PingPong(100000, 20000, 10).start();

    }
}



