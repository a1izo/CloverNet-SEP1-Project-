public class GreenActionEntry {
  private final String name;
  private final String description;
  private final int points;
  private final Date day;

  public GreenActionEntry(String name, String description, int points, Date day) {
    this.name = name;
    this.description = description;
    this.points = points;
    this.day = day;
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

  public Date getDay() {
    return day;
  }
}
