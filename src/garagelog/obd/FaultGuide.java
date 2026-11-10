package garagelog.obd;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Plain-language, step-by-step checks for a few common fault codes.
 * The idea: a code is a clue, not a verdict - so check the cheap and easy things first,
 * and do not just clear the code and hope.
 */
public final class FaultGuide {

    public record FaultInfo(String code, String meaning, List<String> steps) {
    }

    public static final String SAFETY_NOTE =
            "General guidance, not a diagnosis. Hybrid cars have high-voltage parts: never touch or cut "
                    + "the orange cables or the battery pack. If a step is beyond your comfort level, see a mechanic.";

    private static final Map<String, FaultInfo> GUIDES = new LinkedHashMap<>();

    static {
        add(new FaultInfo("P0101", "Mass air flow (MAF) sensor - reading out of range",
                List.of(
                        "Look under the hood: is the MAF sensor plug (usually in the intake pipe after the air filter box) pushed in firmly, and is the wiring undamaged?",
                        "Check the air filter and the intake hose after the sensor for cracks or loose clamps - unmeasured air can confuse the sensor.",
                        "Engine off and sensor unplugged: spray a cleaner made for MAF sensors (not brake or carburettor cleaner) on the sensing element. Do not touch it. Let it dry completely.",
                        "Plug it back in, clear the code, drive normally and check whether the code returns.",
                        "If it returns, the sensor may be worn out - or the cause is elsewhere. Time to see a mechanic.")));
        add(new FaultInfo("P0171", "Fuel mixture too lean (bank 1) - too much air or too little fuel",
                List.of(
                        "Look for air leaks: cracked or loose vacuum hoses and intake pipe clamps.",
                        "Make sure the oil filler cap and the dipstick are fully seated - a loose one can cause a leak.",
                        "Check the air filter, and clean the MAF sensor as described for P0101.",
                        "Clear the code, drive, and check whether it returns.",
                        "If it returns, fuel pressure, injectors and oxygen sensors need proper tests - see a mechanic.")));
        add(new FaultInfo("P0300", "Random or multiple cylinder misfires",
                List.of(
                        "If the check-engine light is FLASHING, reduce load and get the car checked soon: misfires can damage the catalytic converter.",
                        "Note when it happens: cold start, under load, in wet weather?",
                        "Check how old the spark plugs are, and whether the ignition coil plugs are seated firmly.",
                        "Think about the fuel: was the last fill-up from an unusual station?",
                        "If it keeps happening, see a mechanic - do not keep driving with a flashing light.")));
        add(new FaultInfo("P0420", "Catalyst efficiency below threshold (bank 1)",
                List.of(
                        "Check for other codes first (misfires or oxygen sensor codes) - fix those before anything else.",
                        "Listen for exhaust leaks (hissing or ticking) before the catalytic converter.",
                        "Check that the oxygen sensor plugs and wiring are intact.",
                        "Clearing the code only hides the problem; it will come back.",
                        "A new catalytic converter is expensive: get a proper diagnosis before buying parts.")));
    }

    private FaultGuide() {
    }

    private static void add(FaultInfo info) {
        GUIDES.put(info.code(), info);
    }

    public static Optional<FaultInfo> lookup(String code) {
        return Optional.ofNullable(GUIDES.get(code.trim().toUpperCase(Locale.ROOT)));
    }

    public static List<String> knownCodes() {
        return List.copyOf(GUIDES.keySet());
    }
}
