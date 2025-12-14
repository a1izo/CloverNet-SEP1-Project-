public class CommunalTask
{
  private String name;
  private String description;
  private int points;
  private double timeHours;
  private String frequency;
  private int spots;
  private int initialSpots;
  private String type;

  public CommunalTask(String name, String description, int points, double timeHours, String frequency, int spots, String type) {
    this.name = name;
    this.description = description;
    this.points = points;
    this.timeHours = timeHours;
    this.frequency = frequency;
    this.spots = spots;
    this.initialSpots = spots;
    this.type = type;
  }
  public String getName(){
    return name;
  }
  public String getDescription(){
    return description;
  }
  public int getPoints(){
    return points;
  }

  public double getTimeHours() {
    return timeHours;
  }

  public String getFrequency() {
    return frequency;
  }

  public int getSpots() {
    return spots;
  }

  public int getInitialSpots() {
    return initialSpots;
  }

  public String getType() {
    return type;
  }

  public void setWebsiteFields(double timeHours, String frequency, int spots, String type) {
    this.timeHours = timeHours;
    this.frequency = frequency;
    this.spots = spots;
    this.type = type;
  }
}