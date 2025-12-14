public class ScheduledCommunalTask {
  private final String name;
  private final String description;
  private final int points;
  private final double timeHours;
  private final String frequency;
  private final int initialSpots;
  private final String type;
  private Date nextAvailableDate;

  public ScheduledCommunalTask(
      String name,
      String description,
      int points,
      double timeHours,
      String frequency,
      int initialSpots,
      String type,
      Date nextAvailableDate) {
    this.name = name;
    this.description = description;
    this.points = points;
    this.timeHours = timeHours;
    this.frequency = frequency;
    this.initialSpots = initialSpots;
    this.type = type;
    this.nextAvailableDate = nextAvailableDate;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }

  public int getPoints() {
    return points;
  }

  public double getTimeHours() {
    return timeHours;
  }

  public String getFrequency() {
    return frequency;
  }

  public int getInitialSpots() {
    return initialSpots;
  }

  public String getType() {
    return type;
  }

  public Date getNextAvailableDate() {
    return nextAvailableDate;
  }

  public void setNextAvailableDate(Date nextAvailableDate) {
    this.nextAvailableDate = nextAvailableDate;
  }
}
