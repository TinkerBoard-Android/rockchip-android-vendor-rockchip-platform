package com.rockchip.policy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/**
 * Represents a policy configuration, parsed from a JSON file.
 * This class is designed to be parsed by Gson and then "compiled" into a fast,
 * lookup-based structure for runtime execution.
 */
public class PolicyInfo {

    // Fields directly parsed by Gson from JSON
    public int id;
    public String name;
    public String classname;
    public String dexpath;
    public boolean enable;
    public int priority = 99;
    private ArrayList<String> platform_events;
    private ArrayList<ActionMapper> action_mapper;

    // Transient fields for runtime use
    public final transient HashSet<String> events = new HashSet<>();
    private final transient Map<String, Map<String, List<ExecutableAction>>> compiledActions = new HashMap<>();

    /**
     * Called by PolicyLoader after this object is parsed from JSON.
     * It transforms the parsed rule lists into a fast lookup map.
     */
    public void compile() {
        if (platform_events != null) {
            events.addAll(platform_events);
        }

        if (action_mapper == null) return;

        for (ActionMapper mapper : action_mapper) {
            String event = mapper.getEvent();
            if (event == null || mapper.getActions() == null) continue;

            Map<String, List<ExecutableAction>> eventActions = compiledActions.computeIfAbsent(event, k -> new HashMap<>());
            for (Action action : mapper.getActions()) {
                compileAction(eventActions, action);
            }
        }
    }

    private void compileAction(Map<String, List<ExecutableAction>> eventActions, Action action) {
        String actionName = action.getName();
        if (actionName == null) return;

        boolean isStopAction = actionName.startsWith("STOP_");
        String baseName = isStopAction ? actionName.substring(5) : actionName;
        boolean enableFlag = !isStopAction;

        Params params = action.getParams();

        if (params == null) { // e.g., "name": "STOP_POWER_BOOST"
            List<ExecutableAction> actionList = eventActions.computeIfAbsent("*", k -> new ArrayList<>());
            actionList.add(new ExecutableAction(baseName, enableFlag, new HashMap<>()));
            return;
        }

        if ("PROCESS_SCHED".equals(baseName)) {
            if (params.process_sched_rules != null) {
                for (ProcessSchedRule rule : params.process_sched_rules) {
                    String key = rule.component != null ? rule.component : "*";
                    Map<String, Object> executableParams = new HashMap<>();
                    executableParams.put("processName", rule.processName);
                    executableParams.put("duration", rule.duration);
                    executableParams.put("thread_rules", rule.thread_rules);
                    List<ExecutableAction> actionList = eventActions.computeIfAbsent(key, k -> new ArrayList<>());
                    actionList.add(new ExecutableAction(baseName, enableFlag, executableParams));
                }
            }
        } else { // POWER_BOOST, KSWAPD_LITTLE_CORE, etc.
            if (params.rules != null) {
                for (Rule rule : params.rules) {
                    String key = rule.component != null ? rule.component : "*";
                    Map<String, Object> executableParams = new HashMap<>();
                    if (rule.profile != null) executableParams.put("profile", rule.profile);
                    if (rule.duration != null) executableParams.put("duration", rule.duration);
                    if (rule.boost_count != null) executableParams.put("boost_count", rule.boost_count);
                    List<ExecutableAction> actionList = eventActions.computeIfAbsent(key, k -> new ArrayList<>());
                    actionList.add(new ExecutableAction(baseName, enableFlag, executableParams));
                }
            }
        }
    }

    /**
     * Retrieves the list of executable actions for a given event and runtime key (e.g., package name).
     */
    public List<ExecutableAction> getActions(String event, String key) {
        Map<String, List<ExecutableAction>> eventActions = compiledActions.get(event);
        if (eventActions == null) return new ArrayList<>();

        // 1. Try exact match (component or package)
        if (key != null) {
            List<ExecutableAction> specificActions = eventActions.get(key);
            if (specificActions != null) return specificActions;

            // 2. If key is a component, try matching by package only
            int slash = key.indexOf('/');
            if (slash > 0) {
                String pkg = key.substring(0, slash);
                specificActions = eventActions.get(pkg);
                if (specificActions != null) return specificActions;
            }

            // 3. Try matching contains package name
            for (String pkg : eventActions.keySet()) {
                if (key.contains(pkg)) {
                    specificActions = eventActions.get(pkg);
                    if (specificActions != null) return specificActions;
                }
            }
        }

        // 3. Fallback to wildcard
        List<ExecutableAction> wildcardActions = eventActions.get("*");
        return wildcardActions != null ? wildcardActions : new ArrayList<>();
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("PolicyInfo{\n");
        sb.append("  id=").append(id).append("\n");
        sb.append("  name='").append(name).append("'\n");
        sb.append("  classname='").append(classname).append("'\n");
        sb.append("  dexpath='").append(dexpath).append("'\n");
        sb.append("  enable=").append(enable).append("\n");
        sb.append("  priority=").append(priority).append("\n");
        sb.append("  platform_events=").append(platform_events).append("\n");
        sb.append("  events=").append(events).append("\n");
        sb.append("  compiledActions={\n");
        
        for (Map.Entry<String, Map<String, List<ExecutableAction>>> eventEntry : compiledActions.entrySet()) {
            sb.append("    ").append(eventEntry.getKey()).append("={\n");
            
            for (Map.Entry<String, List<ExecutableAction>> keyEntry : eventEntry.getValue().entrySet()) {
                sb.append("      ").append(keyEntry.getKey()).append("=[\n");
                
                for (ExecutableAction action : keyEntry.getValue()) {
                    sb.append("        ").append(action.toString()).append("\n");
                }
                sb.append("      ]\n");
            }
            sb.append("    }\n");
        }
        sb.append("  }\n");
        sb.append('}');
        return sb.toString();
    }

    // --- Nested classes for Gson parsing ---

    public static class ActionMapper {
        String event;
        ArrayList<Action> actions;
        public String getEvent() { return event; }
        public ArrayList<Action> getActions() { return actions; }
    }

    public static class Action {
        String name;
        Params params;
        public String getName() { return name; }
        public Params getParams() { return params; }
    }

    public static class Params {
        List<Rule> rules;
        List<ProcessSchedRule> process_sched_rules;
    }

    public static class Rule {
        String component;
        String profile;
        Integer duration;
        Integer boost_count;

        @Override
        public String toString() {
            return "Rule{" +
                    "component='" + component + '\'' +
                    ", profile='" + profile + '\'' +
                    ", duration=" + duration +
                    ", boost_count=" + boost_count +
                    '}';
        }
    }

    public static class ProcessSchedRule {
        String component;
        String processName;
        Integer duration;
        List<ThreadRule> thread_rules;

        @Override
        public String toString() {
            return "ProcessSchedRule{" +
                    "component='" + component + '\'' +
                    ", processName='" + processName + '\'' +
                    ", duration=" + duration +
                    ", thread_rules=" + thread_rules +
                    '}';
        }
    }

    public static class ThreadRule {
        String threadName;
        String sched;
        Integer priority;
        String cpuMask;

        public String getThreadName() {
            return threadName;
        }

        public String getSched() {
            return sched;
        }

        public Integer getPriority() {
            return priority;
        }

        public String getCpuMask() {
            return cpuMask;
        }

        /**
         * 获取CPU掩码的整数值
         * -100: 未设置
         * -3: super big
         * -2: big
         * -1: little
         * 0: all
         */
        public int getCpuMaskInt() {
            if (cpuMask == null) return -100;
            if (cpuMask.equals("super_big")) return -3;
            if (cpuMask.equals("big")) return -2;
            if (cpuMask.equals("little")) return -1;
            if (cpuMask.equals("all")) return 0;
            try {
                // 支持十进制、十六进制(0x前缀)和二进制(0b前缀)格式
                if (cpuMask.startsWith("0x") || cpuMask.startsWith("0X")) {
                    return Integer.parseInt(cpuMask.substring(2), 16);
                } else if (cpuMask.startsWith("0b") || cpuMask.startsWith("0B")) {
                    return Integer.parseInt(cpuMask.substring(2), 2);
                } else {
                    return Integer.parseInt(cpuMask);
                }
            } catch (NumberFormatException e) {
                return -100;
            }
        }

        @Override
        public String toString() {
            return "ThreadRule{" +
                    "threadName='" + threadName + '\'' +
                    ", sched='" + sched + '\'' +
                    ", priority=" + priority +
                    ", cpuMask='" + cpuMask + '\'' +
                    '}';
        }
    }

    // --- Class for the compiled, executable action ---

    public static class ExecutableAction {
        private final String name;
        private final boolean enable;
        private final Map<String, Object> params;

        public ExecutableAction(String name, boolean enable, Map<String, Object> params) {
            this.name = name;
            this.enable = enable;
            this.params = params;
        }

        public String getName() { return name; }
        public boolean isEnable() { return enable; }
        public Map<String, Object> getParams() { return params; }

        @Override
        public String toString() {
            return "ExecutableAction{" +
                    "name='" + name + '\'' +
                    ", enable=" + enable +
                    ", params=" + params +
                    '}';
        }
    }
}
