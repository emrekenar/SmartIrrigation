package nl.tue.set.smolstream.irrigation;

public class Orchestrator {

    public void run() throws Exception {
        // initialize SMOL
        SmolRunner smol = new SmolRunner();
        smol.start();
        
        for (long i = 80; i < 400; i += 1) {
            long evalMs = System.currentTimeMillis();
            smol.tick();
            evalMs = System.currentTimeMillis() - evalMs;
            if (i >= 100)
            System.out.println(evalMs);
        }

        // cleanup
        smol.terminate();
    }
}
