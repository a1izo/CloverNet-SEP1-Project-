import java.util.ArrayList;
import java.util.List;

public class CommunalPoints {

  private int totalPoints;
  private List<Milestone> milestones;

  public CommunalPoints(int totalPoints) {
    this.totalPoints = totalPoints;
    this.milestones = new ArrayList<>();
  }

  public void set(int totIslPoints) {
    this.totalPoints = totIslPoints;
  }

  public int getTotalPoints() {
    return totalPoints;
  }

  public void addMilestone(Milestone milestone) {
    milestones.add(milestone);
  }

  public void removeMilestone(Milestone milestone) {
    milestones.remove(milestone);
  }

  public void clearMilestones() {
    milestones.clear();
  }

  public void setMilestones(List<Milestone> milestones) {
    this.milestones.clear();
    if (milestones != null) {
      this.milestones.addAll(milestones);
    }
  }

  public List<Milestone> getMilestones() {
    return milestones;
  }
}
