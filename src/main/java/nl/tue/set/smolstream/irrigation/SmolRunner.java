package nl.tue.set.smolstream.irrigation;

import java.util.HashMap;

import org.apache.jena.rdf.model.Model;
import nl.tue.set.smolstream.irrigation.data.Config;
import no.uio.microobject.data.TripleManager;
import no.uio.microobject.main.ReasonerMode;
import no.uio.microobject.main.Settings;
import no.uio.microobject.runtime.REPL;

public class SmolRunner {

    private REPL smolRepl;  // the SMOL REPL (Read-Eval-Print Loop) instance

    public void start() {

        // initialize SMOL REPL
        // String tripleStoreUrl = "http://localhost:3030/SmartIrrigation";
        String tripleStoreUrl = "";
        String backgroundFile = Config.DOMAIN_FILE;
        String background = OwlReader.readFile(backgroundFile);
        HashMap<String, String> extraPrefixes = new HashMap<String, String>();
        extraPrefixes.put(Config.PREFIX_KEY, Config.PREFIX);
        Settings defaultSettings = new Settings(false, false, "out", tripleStoreUrl, background, 
            "https://github.com/Edkamb/SemanticObjects/ontologies/default#", 
            "https://github.com/Edkamb/SemanticObjects/Program#",
            "https://github.com/Edkamb/SemanticObjects/Run" + System.currentTimeMillis() + "#",
            "https://github.com/Edkamb/SemanticObjects#",
            extraPrefixes, false, ReasonerMode.off);  // reasoner off for now

        smolRepl = new REPL(defaultSettings);
        System.out.println("Repl initialized, starting...");

        // to debug
        // smolRepl.command("verbose", "true");

        // read program and run until first breakpoint
        smolRepl.command("read", Config.PROGRAM_FILE);
        System.out.println("Program loaded.");

        // keep all sources until first breakpoint because they are required to construct initial state
        smolRepl.command("auto", "");
        System.out.println("First breakpoint reached");

        // set triple settings: only heap as source
        smolRepl.command("source", "heap true");
        smolRepl.command("source", "staticTable false");
        smolRepl.command("source", "vocabularyFile false");
        smolRepl.command("source", "fmos false");
        smolRepl.command("source", "externalOntology false");
    }

    public Model getModelHeap() {
        TripleManager tm = smolRepl.getInterpreter().getTripleManager();
        return tm.getModel(tm.getCurrentTripleSettings());
    }

    public void tick() {
        smolRepl.command("auto", "");
        // System.out.println("Next breakpoint reached");
    }

    public long tickAndTime() {
        long t0 = System.currentTimeMillis();
        tick();
        long t1 = System.currentTimeMillis();
        // System.out.println("Next breakpoint reached, time taken (ms): " + (end - start));
        return t1 - t0;
    }

    public void terminate() {
        smolRepl.terminate();
        System.out.println("REPL terminated.");
    }
}
