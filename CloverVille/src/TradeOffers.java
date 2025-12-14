public class TradeOffers
{
  private String name;
  private String description;
  private int points;

  private String by;
  private int stock;
  private String type;
  private String urgency;
  private String kind;

  public TradeOffers(String name, String by, String description, int points, int stock, String type) {
    this.name = name;
    this.by = by;
    this.description = description;
    this.points = points;
    this.stock = stock;
    this.type = type;
    this.urgency = "";
    this.kind = "offer";
  }

  public TradeOffers(String name, String by, String description, int points, String urgency, String type) {
    this.name = name;
    this.by = by;
    this.description = description;
    this.points = points;
    this.urgency = urgency;
    this.type = type;
    this.stock = 0;
    this.kind = "request";
  }

  public String getName()
  {
    return name;
  }

  public String getDescription()
  {
    return description;
  }

  public int getPoints()
  {
    return points;
  }

  public String getBy() {
    return by;
  }

  public int getStock() {
    return stock;
  }

  public String getType() {
    return type;
  }

  public String getUrgency() {
    return urgency;
  }

  public String getKind() {
    return kind;
  }

  public void setStock(int stock) {
    this.stock = stock;
  }
}
