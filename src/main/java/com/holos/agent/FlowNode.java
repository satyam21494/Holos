package com.holos.agent;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.holos.workflow.WorkflowPhase;
import java.util.Objects;

/**
 * One step in a {@link FlowGraph}. Every node names the {@link WorkflowPhase} it belongs to and the
 * built-in {@code LifecycleWorkflow} it invokes — a data-defined graph does not get to invent new
 * behaviour, only sequence existing, already-governed workflows.
 *
 * <p>A node invokes either one registered lifecycle workflow or one governed tool. Tool nodes carry
 * the same phase metadata as workflow nodes so the graph validator can keep ordering and root rules
 * uniform while the runtime applies the tool authorization boundary before execution.
 *
 * <p>{@code x}/{@code y} are the node's position on the authoring canvas. They carry no meaning at
 * run time — {@link FlowGraphInterpreter} never reads them — and exist only so a builder's layout
 * survives a save/load round trip. Before they existed, every load re-laid the graph left to right
 * in array order and silently discarded whatever arrangement the author had made. Both are nullable:
 * a graph authored by API rather than by canvas has no layout, and the editor falls back to the same
 * left-to-right placement it always used.
 *
 * @param id           unique within the graph; referenced by {@link FlowEdge}
 * @param phase        which stage of the pipeline this node belongs to
 * @param workflowKey  the built-in workflow key this node invokes, or {@code null} for a tool node
 * @param toolName     the registered/custom tool name this node invokes, or {@code null} for a workflow node
 * @param x            canvas x position, or {@code null} when the graph carries no layout
 * @param y            canvas y position, or {@code null} when the graph carries no layout
 * @param label        optional display name an author gave this step; shown in the editor and in test
 *                     traces, never read by routing ({@value #LABEL_MAX} characters at most)
 * @param successMessage optional replacement for what the caller hears when this step
 *                     {@code COMPLETED}; {@code null} keeps the step's own wording
 * @param failureMessage optional replacement for what the caller hears when this step is
 *                     {@code REJECTED}; {@code null} keeps the step's own wording
 *
 * <p><b>Node contract v{@value FlowGraph#CURRENT_CONTRACT_VERSION}.</b> Exactly the fields above are
 * supported and every one of them is either executed or round-tripped. The record rejects unknown
 * JSON properties instead of ignoring them, because a silently dropped author setting (an
 * expression, a retry count, a knowledge source) looks saved and then never runs. Anything the
 * runtime cannot execute yet is therefore refused at save time and has to be added here, with an
 * interpreter behaviour and a test, before an editor may offer it.
 */
@JsonIgnoreProperties(ignoreUnknown = false)
public record FlowNode(
        String id,
        WorkflowPhase phase,
        String workflowKey,
        String toolName,
        Double x,
        Double y,
        String label,
        String successMessage,
        String failureMessage
) {

    public static final int LABEL_MAX = 80;
    public static final int MESSAGE_MAX = 500;

    public FlowNode {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(phase, "phase");
        if (id.isBlank()) {
            throw new IllegalArgumentException("FlowNode id must not be blank.");
        }
        if ((workflowKey == null || workflowKey.isBlank()) && (toolName == null || toolName.isBlank())) {
            throw new IllegalArgumentException("FlowNode must define a workflowKey or toolName.");
        }
        if (workflowKey != null && !workflowKey.isBlank() && toolName != null && !toolName.isBlank()) {
            throw new IllegalArgumentException("FlowNode cannot define both workflowKey and toolName.");
        }
        label = normalize(label, "label", LABEL_MAX);
        successMessage = normalize(successMessage, "successMessage", MESSAGE_MAX);
        failureMessage = normalize(failureMessage, "failureMessage", MESSAGE_MAX);
    }

    /** Blank means "not set"; an over-long value is refused rather than truncated. */
    private static String normalize(String value, String field, int max) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.strip();
        if (trimmed.length() > max) {
            throw new IllegalArgumentException(
                    "FlowNode " + field + " must be at most " + max + " characters, but was " + trimmed.length() + ".");
        }
        return trimmed;
    }

    /** A node with a stored layout and tool or workflow contract but no authored settings. */
    public FlowNode(String id, WorkflowPhase phase, String workflowKey, String toolName, Double x, Double y) {
        this(id, phase, workflowKey, toolName, x, y, null, null, null);
    }

    /** A workflow node with a stored layout. */
    public FlowNode(String id, WorkflowPhase phase, String workflowKey, Double x, Double y) {
        this(id, phase, workflowKey, null, x, y);
    }

    /** A tool node with no stored layout. */
    public FlowNode(String id, WorkflowPhase phase, String workflowKey, String toolName) {
        this(id, phase, workflowKey, toolName, null, null);
    }

    /** A node with no stored layout — the shape every node had before positions existed. */
    public FlowNode(String id, WorkflowPhase phase, String workflowKey) {
        this(id, phase, workflowKey, null, null, null);
    }

    public FlowNode at(double x, double y) {
        return new FlowNode(id, phase, workflowKey, toolName, x, y, label, successMessage, failureMessage);
    }

    /** The name to show for this step: the author's label, else what it runs, else its id. */
    public String displayName() {
        if (label != null) {
            return label;
        }
        if (isToolNode()) {
            return toolName;
        }
        return workflowKey == null || workflowKey.isBlank() ? id : workflowKey;
    }

    /** Derived from {@code toolName}. Serialized as {@code toolNode} (graphs already stored carry it),
     * but read-only: the value is recomputed on load, never trusted from input, and the strict
     * unknown-field check must not reject graphs that were saved with it. */
    @JsonProperty(value = "toolNode", access = JsonProperty.Access.READ_ONLY)
    public boolean isToolNode() {
        return toolName != null && !toolName.isBlank();
    }
}
