import java.io.PrintStream;
import java.util.*;

/*
 * Question 3: The Smart Lab Control Panel
 *
 * Device 1 ---- * Capability (interface: Power, Brightness, Temperature)
 * Scene  1 ---- * SceneStep   (each step targets one capability key + value)
 * ControlPanel 1 ---- * Device
 *
 * Composition over inheritance: a Device simply holds a map of capabilities, so any
 * combination is possible and a capability can be added at runtime. A new capability
 * (e.g. Timer) is one new class; Device, Scene and SceneStep do not change. Each
 * capability validates its own range, so a device is never left in an invalid state.
 */

interface Capability {
    String key();                       // lookup key, e.g. "brightness"
    String label();                     // display name, e.g. "Brightness"
    String validate(int value);         // null if valid, else the error text
    void apply(int value);
    String successMessage(String deviceName, int value);
}

class PowerCapability implements Capability {
    private boolean on;
    public String key() { return "power"; }
    public String label() { return "Power"; }
    public String validate(int v) { return (v == 0 || v == 1) ? null : "power must be ON (1) or OFF (0)"; }
    public void apply(int v) { on = (v == 1); }
    public String successMessage(String d, int v) { return d + ": " + (v == 1 ? "ON." : "OFF."); }
    boolean isOn() { return on; }
}

class BrightnessCapability implements Capability {
    private int level;
    public String key() { return "brightness"; }
    public String label() { return "Brightness"; }
    public String validate(int v) { return (v >= 0 && v <= 100) ? null : "brightness must be between 0% and 100%"; }
    public void apply(int v) { level = v; }
    public String successMessage(String d, int v) { return d + ": brightness set to " + v + "%."; }
    int level() { return level; }
}

class TemperatureCapability implements Capability {
    private int temp = 24;
    public String key() { return "temperature"; }
    public String label() { return "Temperature"; }
    public String validate(int v) { return (v >= 16 && v <= 30) ? null : "temperature must be between 16°C and 30°C"; }
    public void apply(int v) { temp = v; }
    public String successMessage(String d, int v) { return d + ": temperature set to " + v + "°C."; }
    int temp() { return temp; }
}

class Device {
    final String name;
    private final Map<String, Capability> capabilities = new LinkedHashMap<>();

    Device(String name, Capability... caps) {
        this.name = name;
        for (Capability c : caps) capabilities.put(c.key(), c);
    }

    boolean supports(String key) { return capabilities.containsKey(key); }

    void addCapability(Capability c) {
        capabilities.put(c.key(), c);
        System.out.println(name + ": " + c.label() + " capability added.");
    }

    /** Applies a command; returns true if applied, false if rejected. Device unchanged on rejection. */
    boolean execute(String key, int value) {
        Capability c = capabilities.get(key);
        if (c == null) return false;
        String err = c.validate(value);
        if (err != null) {
            System.out.println("Rejected: " + name + " " + err + ".");
            return false;
        }
        c.apply(value);
        System.out.println(c.successMessage(name, value));
        return true;
    }
}

class SceneStep {
    final String capabilityKey;
    final int value;

    SceneStep(String capabilityKey, int value) {
        this.capabilityKey = capabilityKey;
        this.value = value;
    }
}

class Scene {
    final String name;
    private final List<SceneStep> steps = new ArrayList<>();

    Scene(String name) { this.name = name; }

    Scene step(String key, int value) {
        steps.add(new SceneStep(key, value));
        return this;
    }

    int run(List<Device> devices) {
        System.out.println("Scene '" + name + "' started.");
        int applied = 0;
        for (SceneStep s : steps)
            for (Device d : devices)
                if (d.supports(s.capabilityKey) && d.execute(s.capabilityKey, s.value)) applied++;
        System.out.println("Scene '" + name + "' completed: " + applied + " actions applied.");
        return applied;
    }
}

public class Q3_SmartLabControlPanel {
    public static void main(String[] args) {
        System.setOut(new PrintStream(System.out, true, java.nio.charset.StandardCharsets.UTF_8));
        Device ac = new Device("Lab AC", new PowerCapability(), new TemperatureCapability());
        Device lights = new Device("Ceiling Lights", new PowerCapability(), new BrightnessCapability());
        Device projector = new Device("Projector", new PowerCapability());
        List<Device> lab = Arrays.asList(ac, lights, projector);

        new Scene("Lecture Mode")
                .step("power", 1)
                .step("brightness", 40)
                .step("temperature", 24)
                .run(lab);

        ac.execute("temperature", 12);

        projector.addCapability(new BrightnessCapability());
        projector.execute("brightness", 70);
    }
}
