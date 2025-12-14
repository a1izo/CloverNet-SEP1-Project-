import java.util.ArrayList;

public class Cloverville {

  private ArrayList<Resident> residents;
  private ArrayList<CommunalTask> communalTasks;
  private ArrayList<GreenTask> greenTasks;
  private ArrayList<TradeOffers> tradeOffers;
  private CommunalPoints communalPoints;

  private ArrayList<ScheduledCommunalTask> scheduledCommunalTasks;

  private Date nextPersonalPointsResetDate;
  private String personalPointsResetUnit;
  private int personalPointsResetInterval;

  public Cloverville() {
    residents = new ArrayList<>();
    communalTasks = new ArrayList<>();
    greenTasks = new ArrayList<>();
    tradeOffers = new ArrayList<>();
    communalPoints = new CommunalPoints(0);

    scheduledCommunalTasks = new ArrayList<>();

    nextPersonalPointsResetDate = null;
    personalPointsResetUnit = null;
    personalPointsResetInterval = 0;
  }

  public boolean hasPersonalPointsResetSchedule() {
    return nextPersonalPointsResetDate != null
        && nextPersonalPointsResetDate.isValid()
        && personalPointsResetInterval > 0
        && ("weeks".equalsIgnoreCase(personalPointsResetUnit) || "months".equalsIgnoreCase(personalPointsResetUnit));
  }

  public Date getNextPersonalPointsResetDate() {
    return nextPersonalPointsResetDate;
  }

  public String getPersonalPointsResetUnit() {
    return personalPointsResetUnit;
  }

  public int getPersonalPointsResetInterval() {
    return personalPointsResetInterval;
  }

  public void setPersonalPointsResetSchedule(Date nextDate, String unit, int interval) {
    if (nextDate == null || !nextDate.isValid()) {
      throw new IllegalArgumentException("Next reset date must be a valid date");
    }
    if (interval <= 0) {
      throw new IllegalArgumentException("Reset interval must be positive");
    }
    String u = unit == null ? "" : unit.trim().toLowerCase();
    if (!"weeks".equals(u) && !"months".equals(u)) {
      throw new IllegalArgumentException("Reset unit must be 'weeks' or 'months'");
    }
    nextPersonalPointsResetDate = nextDate;
    personalPointsResetUnit = u;
    personalPointsResetInterval = interval;
  }

  public void recomputeCommunityPointsFromResidents() {
    int total = 0;
    for (Resident r : residents) {
      total += r.getGreenPoints();
    }
    communalPoints.set(total);
    for (Milestone milestone : communalPoints.getMilestones()) {
      milestone.checkCondition(communalPoints);
    }
  }

  public int getNumberOfResidents() {
    return residents.size();
  }
  public void addResident(Resident resident) {
    if (resident == null) {
      throw new IllegalArgumentException("Resident cannot be null");
    }
    String nameKey = normalizeKey(resident.getName());
    if (nameKey.isEmpty()) {
      throw new IllegalArgumentException("Resident name cannot be empty");
    }
    if (!hasFirstAndLastName(resident.getName())) {
      throw new IllegalArgumentException("Resident must have a first and last name");
    }
    if (resident.getDateOfBirth() == null || !resident.getDateOfBirth().isValid()) {
      throw new IllegalArgumentException("Resident must have a valid birthday");
    }
    if (getResidentByName(resident.getName()) != null) {
      throw new IllegalArgumentException("Duplicate resident: '" + resident.getName() + "'");
    }
    residents.add(resident);
    recomputeCommunityPointsFromResidents();
  }
  public void deleteResident(String name) {
    String key = normalizeKey(name);
    residents.removeIf(r -> normalizeKey(r.getName()).equals(key));
    recomputeCommunityPointsFromResidents();
  }

  public void editResident(String name, String newName, int personalPoints, int greenPoints, Date dateOfBirth) {
    editResidentInternal(name, newName, personalPoints, greenPoints, dateOfBirth);
  }

  private void editResidentInternal(String name, String newName, int personalPoints, Integer greenPoints, Date dateOfBirth) {
    Resident resident = getResidentByName(name);
    if (resident == null) return;
    String newKey = normalizeKey(newName);
    if (newKey.isEmpty()) {
      throw new IllegalArgumentException("Resident name cannot be empty");
    }
    if (!hasFirstAndLastName(newName)) {
      throw new IllegalArgumentException("Resident must have a first and last name");
    }
    if (dateOfBirth == null || !dateOfBirth.isValid()) {
      throw new IllegalArgumentException("Resident must have a valid birthday");
    }
    Resident existing = getResidentByName(newName);
    if (existing != null && existing != resident) {
      throw new IllegalArgumentException("Duplicate resident: '" + newName + "'");
    }
    int finalGreenPoints = greenPoints == null ? resident.getGreenPoints() : greenPoints;
    resident.set(newName, personalPoints, finalGreenPoints, dateOfBirth);
    recomputeCommunityPointsFromResidents();
  }

  public Resident getResidentByName(String name) {
    String key = normalizeKey(name);
    if (key.isEmpty()) return null;
    for (Resident resident : residents) {
      if (normalizeKey(resident.getName()).equals(key)) {
        return resident;
      }
    }
    return null;
  }

  public ArrayList<Resident> getResidents() {
    return new ArrayList<>(residents);
  }

  public ArrayList<CommunalTask> getCommunalTasks() {
    return new ArrayList<>(communalTasks);
  }

  public ArrayList<ScheduledCommunalTask> getScheduledCommunalTasks() {
    return new ArrayList<>(scheduledCommunalTasks);
  }

  public void addScheduledCommunalTask(ScheduledCommunalTask scheduledTask) {
    if (scheduledTask == null) return;
    if (scheduledTask.getName() == null || scheduledTask.getName().trim().isEmpty()) return;
    scheduledCommunalTasks.add(scheduledTask);
  }

  public boolean processDueScheduledCommunalTasks() {
    Date today = Date.fromLocalDate(java.time.LocalDate.now());
    return processDueScheduledCommunalTasks(today);
  }

  public boolean processDueScheduledCommunalTasks(Date today) {
    if (today == null || !today.isValid()) return false;
    if (scheduledCommunalTasks.isEmpty()) return false;

    boolean changed = false;
    java.time.LocalDate now = today.toLocalDate();

    for (int i = scheduledCommunalTasks.size() - 1; i >= 0; i--) {
      ScheduledCommunalTask st = scheduledCommunalTasks.get(i);
      if (st == null || st.getNextAvailableDate() == null || !st.getNextAvailableDate().isValid()) continue;
      java.time.LocalDate due = st.getNextAvailableDate().toLocalDate();
      if (!now.isBefore(due)) {
        if (getCommunalTask(st.getName()) == null) {
          CommunalTask t = new CommunalTask(
              st.getName(),
              st.getDescription(),
              st.getPoints(),
              st.getTimeHours(),
              st.getFrequency(),
              st.getInitialSpots(),
              st.getType());
          communalTasks.add(t);
          changed = true;
        }
        scheduledCommunalTasks.remove(i);
        changed = true;
      }
    }
    return changed;
  }

  public ArrayList<GreenTask> getGreenTasks() {
    return new ArrayList<>(greenTasks);
  }

  public ArrayList<TradeOffers> getTradeOffers() {
    return new ArrayList<>(tradeOffers);
  }

  public CommunalPoints getCommunalPoints() {
    return communalPoints;
  }

  public void resetMilestonesAndGreenPoints() {
    for (Resident r : residents) {
      if (r == null) continue;
      r.set(r.getName(), r.getPersonalPoints(), 0, r.getDateOfBirth());
    }
    communalPoints.clearMilestones();
    recomputeCommunityPointsFromResidents();
  }

  public ArrayList<Resident> getResidentsByPoints(int points) {
    ArrayList<Resident> result = new ArrayList<>();
    for (Resident resident : residents) {
      if (resident.getPersonalPoints() >= points) {
        result.add(resident);
      }
    }
    return result;
  }

  public void addCommunalTask(CommunalTask task) {
    communalTasks.add(task);
  }

  public void completeCommunalTask(String residentName, String taskName) {
    Resident resident = getResidentByName(residentName);
    CommunalTask task = getCommunalTask(taskName);

    if (resident == null || task == null) return;
    resident.addPersonalPoints(task.getPoints());
    int currentSpots = task.getSpots();
    if (currentSpots <= 0) {
      throw new IllegalArgumentException("No spots left for this task");
    }
    int newSpots = currentSpots - 1;

    if (newSpots > 0) {
      task.setWebsiteFields(task.getTimeHours(), task.getFrequency(), newSpots, task.getType());
      return;
    }
    String frequency = task.getFrequency();
    Date today = Date.fromLocalDate(java.time.LocalDate.now());
    Date nextDate = computeNextTaskDate(today, frequency);

    int initialSpots = task.getInitialSpots();
    if (initialSpots <= 0) initialSpots = 1;

    scheduledCommunalTasks.add(new ScheduledCommunalTask(
        task.getName(),
        task.getDescription(),
        task.getPoints(),
        task.getTimeHours(),
        frequency,
        initialSpots,
        task.getType(),
        nextDate));

    deleteCommunalTask(task.getName());
  }

  private static Date computeNextTaskDate(Date fromDate, String frequency) {
    if (fromDate == null || !fromDate.isValid()) {
      fromDate = Date.fromLocalDate(java.time.LocalDate.now());
    }
    String f = normalizeKey(frequency);
    if ("daily".equals(f)) {
      return fromDate.plusDays(1);
    }
    if ("weekly".equals(f)) {
      return fromDate.plusWeeks(1);
    }
    if ("monthly".equals(f)) {
      return fromDate.plusMonths(1);
    }
    return fromDate.plusWeeks(1);
  }

  public void addGreenActionTask(GreenTask task) {
    greenTasks.add(task);
  }

  public void completeGreenTask(String residentName, String taskName) {
    Resident resident = getResidentByName(residentName);
    GreenTask task = getGreenTask(taskName);

    if (resident != null && task != null) {
      resident.addGreenPoints(task.getPoints());
      Date today = Date.fromLocalDate(java.time.LocalDate.now());
      resident.addGreenAction(new GreenActionEntry(task.getName(), task.getDescription(), task.getPoints(), today));
      recomputeCommunityPointsFromResidents();
    }
  }


  public void addTradeOffer(TradeOffers offer) {
    tradeOffers.add(offer);
  }


  public void completeTradeOffer(String residentName, String offerName) {
    Resident resident = getResidentByName(residentName);
    TradeOffers offer = getTradeOffer(offerName);

    if (resident != null && offer != null) {
      if ("offer".equalsIgnoreCase(offer.getKind())) { // redeem offer
        if (offer.getStock() <= 0) {
          throw new IllegalArgumentException("Offer out of stock: '" + offer.getName() + "'");
        }
        if (resident.getPersonalPoints() < offer.getPoints()) {
          throw new IllegalArgumentException("Not enough points to redeem offer");
        }
        resident.subtractPersonalPoints(offer.getPoints());
        int newStock = offer.getStock() - 1;
        if (newStock <= 0) {
          tradeOffers.remove(offer);
        } else {
          offer.setStock(newStock);
        }
      } else { // complete request
        if (normalizeKey(resident.getName()).equals(normalizeKey(offer.getBy()))) {
          throw new IllegalArgumentException("You cannot complete your own request");
        }
        resident.addPersonalPoints(offer.getPoints());
        tradeOffers.remove(offer);
      }
    }
  }

  public void resetResidentsPersonalPoints() {
    for (Resident resident : residents) {
      int personal = resident.getPersonalPoints();
      if (personal != 0) {
        resident.addGreenPoints(personal);
      }
      resident.set(resident.getName(), 0, resident.getGreenPoints(), resident.getDateOfBirth());
    }
    recomputeCommunityPointsFromResidents();
  }

  public CommunalTask getCommunalTask(String name) {
    String key = normalizeKey(name);
    for (CommunalTask task : communalTasks) {
      if (normalizeKey(task.getName()).equals(key)) {
        return task;
      }
    }
    return null;
  }

  public GreenTask getGreenTask(String name) {
    String key = normalizeKey(name);
    for (GreenTask task : greenTasks) {
      if (normalizeKey(task.getName()).equals(key)) {
        return task;
      }
    }
    return null;
  }

  public TradeOffers getTradeOffer(String name) {
    String key = normalizeKey(name);
    for (TradeOffers offer : tradeOffers) {
      if (normalizeKey(offer.getName()).equals(key)) {
        return offer;
      }
    }
    return null;
  }

  public void deleteCommunalTask(String name) {
    String key = normalizeKey(name);
    communalTasks.removeIf(t -> normalizeKey(t.getName()).equals(key));
  }

  public void deleteGreenTask(String name) {
    String key = normalizeKey(name);
    greenTasks.removeIf(t -> normalizeKey(t.getName()).equals(key));
  }

  public void deleteTradeOffer(String name) {
    String key = normalizeKey(name);
    tradeOffers.removeIf(t -> normalizeKey(t.getName()).equals(key));
  }

  private static String normalizeKey(String text) {
    return text == null ? "" : text.trim().toLowerCase();
  }

  private static boolean hasFirstAndLastName(String name) {
    if (name == null) return false;
    String s = name.trim();
    if (s.isEmpty()) return false;
    String[] parts = s.split("\\s+");
    return parts.length >= 2;
  }
}