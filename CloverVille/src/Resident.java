public class Resident {
  private String name;
  private int personalPoints;
  private int greenPoints;
  private Date dateOfBirth;
  private final java.util.List<GreenActionEntry> greenActions = new java.util.ArrayList<>();

  public Resident(String name, int personalPoints, int greenPoints, Date dateOfBirth) {
    this.name = name;
    this.personalPoints = personalPoints;
    this.greenPoints = greenPoints;
    this.dateOfBirth = dateOfBirth;
  }

  public String getName() {
    return name;
  }

  public int getPersonalPoints() {
    return personalPoints;
  }

  public int getGreenPoints() {
    return greenPoints;
  }

  public Date getDateOfBirth() {
    return dateOfBirth;
  }

  public java.util.List<GreenActionEntry> getGreenActions() {
    return new java.util.ArrayList<>(greenActions);
  }

  public void addGreenAction(GreenActionEntry entry) {
    if (entry == null) return;
    greenActions.add(entry);
  }

  public void set(String name, int personalPoints, int greenPoints, Date dateOfBirth) {
    this.name = name;
    this.personalPoints = personalPoints;
    this.greenPoints = greenPoints;
    this.dateOfBirth = dateOfBirth;
  }

  public void addPersonalPoints(int points) {
    this.personalPoints += points;
  }

  public void subtractPersonalPoints(int points) {
    this.personalPoints -= points;
  }

  public void addGreenPoints(int points) {
    this.greenPoints += points;
  }
}