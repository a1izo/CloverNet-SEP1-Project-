public class Date
{
  private int day;
  private int month;
  private int year;
  public Date(int day, int month, int year){
    this.day=day;
    this.month=month;
    this.year=year;
  }
  public void set(int day, int month, int year){
    this.day=day;
    this.month=month;
    this.year=year;
  }
  public int getDay(){
    return day;
  }
  public int getMonth(){
    return month;
  }
  public int getYear(){
    return year;
  }
  public Date copy(){
    return new Date(day, month, year);
  }

  public boolean isValid() {
    try {
      java.time.LocalDate.of(year, month, day);
      return true;
    } catch (Exception e) {
      return false;
    }
  }

  public java.time.LocalDate toLocalDate() {
    return java.time.LocalDate.of(year, month, day);
  }

  public static Date fromLocalDate(java.time.LocalDate date) {
    if (date == null) return null;
    return new Date(date.getDayOfMonth(), date.getMonthValue(), date.getYear());
  }

  public Date plusMonths(int months) {
    java.time.LocalDate next = toLocalDate().plusMonths(months);
    return fromLocalDate(next);
  }

  public Date plusWeeks(int weeks) {
    java.time.LocalDate next = toLocalDate().plusWeeks(weeks);
    return fromLocalDate(next);
  }

  public Date plusDays(int days) {
    java.time.LocalDate next = toLocalDate().plusDays(days);
    return fromLocalDate(next);
  }
  @Override
  public String toString() {
    return day + "/" + month + "/" + year;
  }
  @Override
  public boolean equals(Object obj) {
    if(this==obj){
      return true;
    }
    if (obj==null || getClass()!=obj.getClass()) return false;
    Date d = (Date) obj;
    return day == d.day && month == d.month && year == d.year;
  }
}
