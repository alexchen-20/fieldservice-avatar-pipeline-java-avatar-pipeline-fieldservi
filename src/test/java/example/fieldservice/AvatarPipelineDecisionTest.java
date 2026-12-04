package example.fieldservice;

public final class AvatarPipelineDecisionTest {
    public static void main(String[] args) {
        WorkOrderPhoto ready = new WorkOrderPhoto("u-17", "crew.jpg", "assigned", true);
        WorkOrderPhoto waiting = new WorkOrderPhoto("u-17", "crew.jpg", "queued", true);
        if (!AvatarPipelineDecision.shouldProcess(ready)) throw new AssertionError("assigned follow-up should process");
        if (AvatarPipelineDecision.shouldProcess(waiting)) throw new AssertionError("queued work should wait");
        System.out.println("Avatar decision test passed");
    }
}
