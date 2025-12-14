public class Milestone {
  private String name;
  private int threshold;
  private String rewardDescription;
  private boolean isCompleted;

  public Milestone(String name, String description, int points) {
    this.name = name;
    this.rewardDescription = description;
    this.threshold = points;
    this.isCompleted = false;
  }

  public String getName() {
    return name;
  }

  public int getThreshold() {
    return threshold;
  }

  public String getRewardDescription() {
    return rewardDescription;
  }

  public boolean getIsCompleted() {
    return isCompleted;
  }

  public boolean checkCondition(CommunalPoints communalPoints) {
    if (!isCompleted && communalPoints.getTotalPoints() >= threshold) {
      isCompleted = true;
    }
    return isCompleted;
  }
}
