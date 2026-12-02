package spaceinc.config;

/**
 * The rules for logistics drones, listed under "logistics" in config/items.yaml.
 *
 * @param bufferJobs jobs' worth of each input a factory is filled to, unless the factory sets its own
 */
public record LogisticsRules(int bufferJobs) {
    public static final int MIN_BUFFER_JOBS = 1;
    public static final int MAX_BUFFER_JOBS = 10;
    /** For a config without a "logistics" section. */
    static final LogisticsRules DEFAULT = new LogisticsRules(2);

    static LogisticsRules read(YamlSection def) {
        int jobs = def.wholeNumber("bufferJobs", MIN_BUFFER_JOBS);
        if (jobs > MAX_BUFFER_JOBS) throw def.error("bufferJobs", "must be at most " + MAX_BUFFER_JOBS);
        return new LogisticsRules(jobs);
    }

    public static LogisticsRules get() {
        return ItemCatalog.get().logistics;
    }

    /** Keeps a chosen buffer within what a factory may ask for. */
    public static int clampJobs(int jobs) {
        return Math.max(MIN_BUFFER_JOBS, Math.min(MAX_BUFFER_JOBS, jobs));
    }
}
