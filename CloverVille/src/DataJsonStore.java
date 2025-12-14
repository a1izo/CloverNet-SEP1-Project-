import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DataJsonStore {
  private DataJsonStore() {}

  private static final String RESET_SCHEDULE_KEY = "personalPointsReset";
  private static final String SCHEDULED_TASKS_KEY = "scheduledCommunalTasks";
  private static final String GREEN_TASKS_KEY = "greenTasks";
  private static final String RESIDENT_GREEN_ACTIONS_KEY = "greenActions";

  public static Path findDataJsonPath() {
    Path here = Paths.get("").toAbsolutePath().normalize();

    Path[] candidates = new Path[] {
        here.resolve("website").resolve("data.json"), // common workspace layout
      here.resolve("..").resolve("website").resolve("data.json").normalize(),
      here.resolve("..").resolve("..").resolve("website").resolve("data.json").normalize(),
      here.resolve("..").resolve("..").resolve("..").resolve("website").resolve("data.json").normalize(),
    };

    for (Path p : candidates) {
      if (Files.exists(p)) return p;
    }

    Path cur = here;
    for (int i = 0; i < 8 && cur != null; i++) {
      Path p = cur.resolve("website").resolve("data.json");
      if (Files.exists(p)) return p;
      cur = cur.getParent();
    }

    return candidates[0];
  }

  public static Cloverville loadOrCreate(Path dataJsonPath) {
    if (dataJsonPath == null) dataJsonPath = findDataJsonPath();
    if (!Files.exists(dataJsonPath)) {
      Cloverville cloverville = new Cloverville();
      save(dataJsonPath, cloverville);
      return cloverville;
    }
    return load(dataJsonPath);
  }

  public static Cloverville load(Path dataJsonPath) {
    try {
      String json = Files.readString(dataJsonPath, StandardCharsets.UTF_8);
      Object parsed = JsonMini.parse(json);
      if (!(parsed instanceof Map)) {
        throw new IllegalArgumentException("data.json root must be a JSON object");
      }
      @SuppressWarnings("unchecked")
      Map<String, Object> root = (Map<String, Object>) parsed;

      Cloverville cloverville = new Cloverville();

      List<Object> residents = asList(root.get("residents"));
      for (Object rObj : residents) {
        if (!(rObj instanceof Map)) continue;
        @SuppressWarnings("unchecked")
        Map<String, Object> r = (Map<String, Object>) rObj;
        String name = asString(r.get("name"));
        int personalPoints = asInt(r.get("personalPoints"), 0);
        int greenPoints = asInt(r.get("greenPoints"), 0);
        Date dob = parseBirthday(asString(r.get("birthday")));
        if (name == null || name.trim().isEmpty()) continue;
        try {
          Resident resident = new Resident(name, personalPoints, greenPoints, dob);
          List<Object> actions = asList(r.get(RESIDENT_GREEN_ACTIONS_KEY));
          for (Object aObj : actions) {
            if (!(aObj instanceof Map)) continue;
            @SuppressWarnings("unchecked")
            Map<String, Object> a = (Map<String, Object>) aObj;
            String actionName = asString(a.get("name"));
            String actionDesc = asString(a.get("description"));
            int points = asInt(a.get("points"), asInt(a.get("greenPoints"), 0));
            Date day = parseDate(asString(a.get("day")));
            if (actionName == null || actionName.trim().isEmpty()) continue;
            if (day == null) continue;
            resident.addGreenAction(new GreenActionEntry(actionName, actionDesc, points, day));
          }

          cloverville.addResident(resident);
        } catch (IllegalArgumentException ignored) {
        }
      }

      cloverville.recomputeCommunityPointsFromResidents();

      List<Object> communalTasks = asList(root.get("communalTasks"));
      for (Object tObj : communalTasks) {
        if (!(tObj instanceof Map)) continue;
        @SuppressWarnings("unchecked")
        Map<String, Object> t = (Map<String, Object>) tObj;
        String name = asString(t.get("name"));
        String description = asString(t.get("description"));
        int points = asInt(t.get("points"), 0);
        double timeHours = asDouble(t.get("timeHours"), 0.0);
        String frequency = asString(t.get("frequency"));
        int spots = asInt(t.get("spots"), 0);
        String type = asString(t.get("type"));
        if (name == null || name.trim().isEmpty()) continue;
        CommunalTask task = new CommunalTask(name, description, points, timeHours, frequency, spots, type);
        cloverville.addCommunalTask(task);
      }

      List<Object> greenTasks = asList(root.get(GREEN_TASKS_KEY));
      for (Object gObj : greenTasks) {
        if (!(gObj instanceof Map)) continue;
        @SuppressWarnings("unchecked")
        Map<String, Object> g = (Map<String, Object>) gObj;
        String name = asString(g.get("name"));
        String description = asString(g.get("description"));
        int points = asInt(g.get("points"), asInt(g.get("greenPoints"), 0));
        if (name == null || name.trim().isEmpty()) continue;
        cloverville.addGreenActionTask(new GreenTask(name, description, points));
      }

      List<Object> scheduled = asList(root.get(SCHEDULED_TASKS_KEY));
      for (Object sObj : scheduled) {
        if (!(sObj instanceof Map)) continue;
        @SuppressWarnings("unchecked")
        Map<String, Object> s = (Map<String, Object>) sObj;
        String name = asString(s.get("name"));
        String description = asString(s.get("description"));
        int points = asInt(s.get("points"), 0);
        double timeHours = asDouble(s.get("timeHours"), 0.0);
        String frequency = asString(s.get("frequency"));
        int initialSpots = asInt(s.get("initialSpots"), 1);
        String type = asString(s.get("type"));
        Date nextDate = parseDate(asString(s.get("nextAvailableDate")));
        if (name == null || name.trim().isEmpty()) continue;
        if (nextDate == null) continue;
        cloverville.addScheduledCommunalTask(new ScheduledCommunalTask(
            name,
            description,
            points,
            timeHours,
            frequency,
            initialSpots,
            type,
            nextDate));
      }

      List<Object> offers = asList(root.get("offers"));
      for (Object oObj : offers) {
        if (!(oObj instanceof Map)) continue;
        @SuppressWarnings("unchecked")
        Map<String, Object> o = (Map<String, Object>) oObj;
        String name = asString(o.get("name"));
        String by = asString(o.get("by"));
        String description = asString(o.get("description"));
        int points = asInt(o.get("points"), 0);
        int stock = asInt(o.get("stock"), 0);
        String type = asString(o.get("type"));
        if (name == null || name.trim().isEmpty()) continue;
        TradeOffers offer = new TradeOffers(name, by, description, points, stock, type);
        cloverville.addTradeOffer(offer);
      }

      List<Object> requests = asList(root.get("requests"));
      for (Object oObj : requests) {
        if (!(oObj instanceof Map)) continue;
        @SuppressWarnings("unchecked")
        Map<String, Object> o = (Map<String, Object>) oObj;
        String name = asString(o.get("name"));
        String by = asString(o.get("by"));
        String description = asString(o.get("description"));
        int points = asInt(o.get("points"), 0);
        String urgency = asString(o.get("urgency"));
        String type = asString(o.get("type"));
        if (name == null || name.trim().isEmpty()) continue;
        TradeOffers req = new TradeOffers(name, by, description, points, urgency, type);
        cloverville.addTradeOffer(req);
      }

      List<Object> milestones = asList(root.get("milestones"));
      List<Milestone> ms = new ArrayList<>();
      for (Object mObj : milestones) {
        if (!(mObj instanceof Map)) continue;
        @SuppressWarnings("unchecked")
        Map<String, Object> m = (Map<String, Object>) mObj;
        String name = asString(m.get("name"));
        String description = asString(m.get("description"));
        int points = asInt(m.get("points"), 0);
        if (name == null || name.trim().isEmpty()) continue;
        ms.add(new Milestone(name, description, points));
      }
      cloverville.getCommunalPoints().setMilestones(ms);

      Map<String, Object> resetSchedule = asMap(root.get(RESET_SCHEDULE_KEY));
      if (!resetSchedule.isEmpty()) {
        Date nextDate = parseDate(asString(resetSchedule.get("nextDate")));
        String unit = safeLower(asString(resetSchedule.get("unit")));
        int interval = asInt(resetSchedule.get("interval"), 0);
        if (nextDate != null && interval > 0 && ("weeks".equals(unit) || "months".equals(unit))) {
          try {
            cloverville.setPersonalPointsResetSchedule(nextDate, unit, interval);
          } catch (IllegalArgumentException ignored) {
          }
        }
      }

      return cloverville;
    } catch (IOException e) {
      throw new RuntimeException("Failed to read data.json: " + dataJsonPath, e);
    }
  }

  public static void save(Path dataJsonPath, Cloverville cloverville) {
    if (dataJsonPath == null) dataJsonPath = findDataJsonPath();
    if (cloverville == null) throw new IllegalArgumentException("cloverville is null");

    Map<String, Object> root = new LinkedHashMap<>();
    root.put("count", cloverville.getNumberOfResidents());
    cloverville.recomputeCommunityPointsFromResidents();
    root.put("communityPoints", cloverville.getCommunalPoints().getTotalPoints());

    if (cloverville.hasPersonalPointsResetSchedule()) {
      Map<String, Object> schedule = new LinkedHashMap<>();
      schedule.put("nextDate", formatDate(cloverville.getNextPersonalPointsResetDate()));
      schedule.put("unit", cloverville.getPersonalPointsResetUnit());
      schedule.put("interval", cloverville.getPersonalPointsResetInterval());
      root.put(RESET_SCHEDULE_KEY, schedule);
    }

    List<Object> residents = new ArrayList<>();
    for (Resident r : cloverville.getResidents()) {
      Map<String, Object> rr = new LinkedHashMap<>();
      rr.put("name", r.getName());
      rr.put("greenPoints", r.getGreenPoints());
      rr.put("personalPoints", r.getPersonalPoints());
      if (r.getDateOfBirth() != null) {
        rr.put("birthday", formatDate(r.getDateOfBirth()));
      }

      List<GreenActionEntry> actions = r.getGreenActions();
      if (!actions.isEmpty()) {
        List<Object> actionList = new ArrayList<>();
        for (GreenActionEntry a : actions) {
          Map<String, Object> aa = new LinkedHashMap<>();
          aa.put("name", a.getName());
          aa.put("description", a.getDescription());
          aa.put("points", a.getPoints());
          if (a.getDay() != null) {
            aa.put("day", formatDate(a.getDay()));
          }
          actionList.add(aa);
        }
        rr.put(RESIDENT_GREEN_ACTIONS_KEY, actionList);
      }

      residents.add(rr);
    }
    root.put("residents", residents);

    List<Object> communalTasks = new ArrayList<>();
    for (CommunalTask t : cloverville.getCommunalTasks()) {
      Map<String, Object> tt = new LinkedHashMap<>();
      tt.put("name", t.getName());
      tt.put("description", t.getDescription());
      tt.put("points", t.getPoints());
      tt.put("timeHours", t.getTimeHours());
      tt.put("frequency", t.getFrequency());
      tt.put("spots", t.getSpots());
      tt.put("type", t.getType());
      communalTasks.add(tt);
    }
    root.put("communalTasks", communalTasks);

    List<Object> greenTasks = new ArrayList<>();
    for (GreenTask g : cloverville.getGreenTasks()) {
      Map<String, Object> gg = new LinkedHashMap<>();
      gg.put("name", g.getName());
      gg.put("description", g.getDescription());
      gg.put("points", g.getPoints());
      greenTasks.add(gg);
    }
    if (!greenTasks.isEmpty()) {
      root.put(GREEN_TASKS_KEY, greenTasks);
    }

    List<Object> scheduledTasks = new ArrayList<>();
    for (ScheduledCommunalTask st : cloverville.getScheduledCommunalTasks()) {
      Map<String, Object> ss = new LinkedHashMap<>();
      ss.put("name", st.getName());
      ss.put("description", st.getDescription());
      ss.put("points", st.getPoints());
      ss.put("timeHours", st.getTimeHours());
      ss.put("frequency", st.getFrequency());
      ss.put("initialSpots", st.getInitialSpots());
      ss.put("type", st.getType());
      if (st.getNextAvailableDate() != null) {
        ss.put("nextAvailableDate", formatDate(st.getNextAvailableDate()));
      }
      scheduledTasks.add(ss);
    }
    if (!scheduledTasks.isEmpty()) {
      root.put(SCHEDULED_TASKS_KEY, scheduledTasks);
    }

    List<Object> offers = new ArrayList<>();
    List<Object> requests = new ArrayList<>();
    for (TradeOffers t : cloverville.getTradeOffers()) {
      String kind = safeLower(t.getKind());
      if ("request".equals(kind)) {
        Map<String, Object> rr = new LinkedHashMap<>();
        rr.put("name", t.getName());
        rr.put("by", t.getBy());
        rr.put("description", t.getDescription());
        rr.put("points", t.getPoints());
        rr.put("urgency", t.getUrgency());
        rr.put("type", t.getType());
        requests.add(rr);
      } else {
        Map<String, Object> oo = new LinkedHashMap<>();
        oo.put("name", t.getName());
        oo.put("by", t.getBy());
        oo.put("description", t.getDescription());
        oo.put("points", t.getPoints());
        oo.put("stock", t.getStock());
        oo.put("type", t.getType());
        offers.add(oo);
      }
    }
    root.put("offers", offers);
    root.put("requests", requests);

    List<Object> milestones = new ArrayList<>();
    for (Milestone m : cloverville.getCommunalPoints().getMilestones()) {
      Map<String, Object> mm = new LinkedHashMap<>();
      mm.put("name", m.getName());
      mm.put("description", m.getRewardDescription());
      mm.put("points", m.getThreshold());
      milestones.add(mm);
    }
    root.put("milestones", milestones);

    String json = JsonMini.stringify(root, 2) + System.lineSeparator();

    try {
      Files.createDirectories(dataJsonPath.toAbsolutePath().normalize().getParent());
      Files.writeString(dataJsonPath, json, StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new RuntimeException("Failed to write data.json: " + dataJsonPath, e);
    }
  }

  private static String safeLower(String s) {
    return s == null ? "" : s.trim().toLowerCase();
  }

  private static String asString(Object o) {
    if (o == null) return null;
    return String.valueOf(o);
  }

  private static int asInt(Object o, int fallback) {
    if (o == null) return fallback;
    if (o instanceof Number) return (int) Math.round(((Number) o).doubleValue());
    try {
      return Integer.parseInt(String.valueOf(o));
    } catch (NumberFormatException e) {
      return fallback;
    }
  }

  private static double asDouble(Object o, double fallback) {
    if (o == null) return fallback;
    if (o instanceof Number) return ((Number) o).doubleValue();
    try {
      return Double.parseDouble(String.valueOf(o));
    } catch (NumberFormatException e) {
      return fallback;
    }
  }

  private static List<Object> asList(Object o) {
    if (o instanceof List) {
      @SuppressWarnings("unchecked")
      List<Object> l = (List<Object>) o;
      return l;
    }
    return new ArrayList<>();
  }

  private static Map<String, Object> asMap(Object o) {
    if (o instanceof Map) {
      @SuppressWarnings("unchecked")
      Map<String, Object> m = (Map<String, Object>) o;
      return m;
    }
    return new LinkedHashMap<>();
  }

  private static Date parseBirthday(String birthday) {
    return parseDate(birthday);
  }

  private static Date parseDate(String value) {
    if (value == null) return null;
    String s = value.trim();
    if (s.isEmpty()) return null;
    String[] parts = s.split("[-/]");
    if (parts.length != 3) return null;
    try {
      int day;
      int month;
      int year;
      if (parts[0].length() == 4) {
        year = Integer.parseInt(parts[0]);
        month = Integer.parseInt(parts[1]);
        day = Integer.parseInt(parts[2]);
      } else {
        day = Integer.parseInt(parts[0]);
        month = Integer.parseInt(parts[1]);
        year = Integer.parseInt(parts[2]);
      }
      Date d = new Date(day, month, year);
      return d.isValid() ? d : null;
    } catch (Exception e) {
      return null;
    }
  }

  private static String formatDate(Date date) {
    int y = date.getYear();
    int m = date.getMonth();
    int d = date.getDay();
    return String.format("%02d-%02d-%04d", d, m, y);
  }

  private static final class JsonMini {
    private JsonMini() {}

    static Object parse(String text) {
      if (text == null) throw new IllegalArgumentException("JSON text is null");
      Parser p = new Parser(text);
      Object value = p.parseValue();
      p.skipWs();
      if (!p.isEof()) {
        throw new IllegalArgumentException("Unexpected trailing content at position " + p.pos);
      }
      return value;
    }

    static String stringify(Object value) {
      return stringify(value, 2);
    }

    static String stringify(Object value, int indentSpaces) {
      StringBuilder sb = new StringBuilder();
      Writer.writeValue(sb, value, indentSpaces, 0);
      return sb.toString();
    }

    private static final class Parser {
      private final String s;
      private int pos;

      Parser(String s) {
        this.s = s;
        this.pos = 0;
      }

      boolean isEof() {
        return pos >= s.length();
      }

      void skipWs() {
        while (!isEof()) {
          char c = s.charAt(pos);
          if (c == ' ' || c == '\n' || c == '\r' || c == '\t' || c == '\uFEFF' || c == '\u0000') {
            pos++;
          } else {
            break;
          }
        }
      }

      Object parseValue() {
        skipWs();
        if (isEof()) throw new IllegalArgumentException("Unexpected end of JSON");
        char c = s.charAt(pos);
        if (c == '{') return parseObject();
        if (c == '[') return parseArray();
        if (c == '"') return parseString();
        if (c == 't' || c == 'f') return parseBoolean();
        if (c == 'n') return parseNull();
        if (c == '-' || (c >= '0' && c <= '9')) return parseNumber();
        throw new IllegalArgumentException("Unexpected character '" + c + "' at position " + pos);
      }

      Map<String, Object> parseObject() {
        expect('{');
        skipWs();
        Map<String, Object> obj = new LinkedHashMap<>();
        if (peek('}')) {
          pos++;
          return obj;
        }
        while (true) {
          skipWs();
          String key = parseString();
          skipWs();
          expect(':');
          Object value = parseValue();
          obj.put(key, value);
          skipWs();
          if (peek(',')) {
            pos++;
            continue;
          }
          if (peek('}')) {
            pos++;
            break;
          }
          throw new IllegalArgumentException("Expected ',' or '}' at position " + pos);
        }
        return obj;
      }

      List<Object> parseArray() {
        expect('[');
        skipWs();
        List<Object> arr = new ArrayList<>();
        if (peek(']')) {
          pos++;
          return arr;
        }
        while (true) {
          Object v = parseValue();
          arr.add(v);
          skipWs();
          if (peek(',')) {
            pos++;
            continue;
          }
          if (peek(']')) {
            pos++;
            break;
          }
          throw new IllegalArgumentException("Expected ',' or ']' at position " + pos);
        }
        return arr;
      }

      String parseString() {
        expect('"');
        StringBuilder out = new StringBuilder();
        while (!isEof()) {
          char c = s.charAt(pos++);
          if (c == '"') {
            return out.toString();
          }
          if (c == '\\') {
            if (isEof()) throw new IllegalArgumentException("Unterminated escape at end of string");
            char e = s.charAt(pos++);
            switch (e) {
              case '"': out.append('"'); break;
              case '\\': out.append('\\'); break;
              case '/': out.append('/'); break;
              case 'b': out.append('\b'); break;
              case 'f': out.append('\f'); break;
              case 'n': out.append('\n'); break;
              case 'r': out.append('\r'); break;
              case 't': out.append('\t'); break;
              case 'u':
                if (pos + 4 > s.length()) throw new IllegalArgumentException("Invalid unicode escape at position " + (pos - 2));
                int codePoint = 0;
                for (int i = 0; i < 4; i++) {
                  char h = s.charAt(pos++);
                  int v = hex(h);
                  if (v < 0) throw new IllegalArgumentException("Invalid unicode escape at position " + (pos - 1));
                  codePoint = (codePoint << 4) | v;
                }
                out.append((char) codePoint);
                break;
              default:
                  throw new IllegalArgumentException("Invalid escape \\\\" + e + " at position " + (pos - 1));
            }
          } else {
            out.append(c);
          }
        }
        throw new IllegalArgumentException("Unterminated string");
      }

      Object parseNumber() {
        int start = pos;
        if (peek('-')) pos++;
        while (!isEof()) {
          char c = s.charAt(pos);
          if (c >= '0' && c <= '9') pos++; else break;
        }
        boolean isFloat = false;
        if (peek('.')) {
          isFloat = true;
          pos++;
          while (!isEof()) {
            char c = s.charAt(pos);
            if (c >= '0' && c <= '9') pos++; else break;
          }
        }
        if (!isEof()) {
          char c = s.charAt(pos);
          if (c == 'e' || c == 'E') {
            isFloat = true;
            pos++;
            if (peek('+') || peek('-')) pos++;
            while (!isEof()) {
              char d = s.charAt(pos);
              if (d >= '0' && d <= '9') pos++; else break;
            }
          }
        }
        String num = s.substring(start, pos);
        try {
          if (isFloat) return Double.valueOf(num);
          return Long.valueOf(num);
        } catch (NumberFormatException e) {
          throw new IllegalArgumentException("Invalid number '" + num + "'", e);
        }
      }

      Boolean parseBoolean() {
        if (match("true")) return Boolean.TRUE;
        if (match("false")) return Boolean.FALSE;
        throw new IllegalArgumentException("Invalid boolean at position " + pos);
      }

      Object parseNull() {
        if (match("null")) return null;
        throw new IllegalArgumentException("Invalid null at position " + pos);
      }

      boolean peek(char c) {
        return !isEof() && s.charAt(pos) == c;
      }

      void expect(char c) {
        if (isEof() || s.charAt(pos) != c) {
          throw new IllegalArgumentException("Expected '" + c + "' at position " + pos);
        }
        pos++;
      }

      boolean match(String lit) {
        if (s.regionMatches(pos, lit, 0, lit.length())) {
          pos += lit.length();
          return true;
        }
        return false;
      }

      int hex(char c) {
        if (c >= '0' && c <= '9') return c - '0';
        if (c >= 'a' && c <= 'f') return 10 + (c - 'a');
        if (c >= 'A' && c <= 'F') return 10 + (c - 'A');
        return -1;
      }
    }

    private static final class Writer {
      static void writeValue(StringBuilder sb, Object v, int indent, int level) {
        if (v == null) {
          sb.append("null");
        } else if (v instanceof String) {
          sb.append('"').append(escape((String) v)).append('"');
        } else if (v instanceof Boolean) {
          sb.append(((Boolean) v).booleanValue() ? "true" : "false");
        } else if (v instanceof Number) {
          sb.append(numberToString((Number) v));
        } else if (v instanceof Map) {
          @SuppressWarnings("unchecked")
          Map<String, Object> obj = (Map<String, Object>) v;
          writeObject(sb, obj, indent, level);
        } else if (v instanceof List) {
          @SuppressWarnings("unchecked")
          List<Object> arr = (List<Object>) v;
          writeArray(sb, arr, indent, level);
        } else {
          sb.append('"').append(escape(String.valueOf(v))).append('"');
        }
      }

      static void writeObject(StringBuilder sb, Map<String, Object> obj, int indent, int level) {
        sb.append('{');
        if (obj.isEmpty()) {
          sb.append('}');
          return;
        }
        boolean pretty = indent > 0;
        if (pretty) sb.append('\n');
        int i = 0;
        for (Map.Entry<String, Object> e : obj.entrySet()) {
          if (pretty) indent(sb, indent, level + 1);
          sb.append('"').append(escape(e.getKey())).append('"').append(':');
          if (pretty) sb.append(' ');
          writeValue(sb, e.getValue(), indent, level + 1);
          i++;
          if (i < obj.size()) sb.append(',');
          if (pretty) sb.append('\n');
        }
        if (pretty) indent(sb, indent, level);
        sb.append('}');
      }

      static void writeArray(StringBuilder sb, List<Object> arr, int indent, int level) {
        sb.append('[');
        if (arr.isEmpty()) {
          sb.append(']');
          return;
        }
        boolean pretty = indent > 0;
        if (pretty) sb.append('\n');
        for (int i = 0; i < arr.size(); i++) {
          if (pretty) indent(sb, indent, level + 1);
          writeValue(sb, arr.get(i), indent, level + 1);
          if (i < arr.size() - 1) sb.append(',');
          if (pretty) sb.append('\n');
        }
        if (pretty) indent(sb, indent, level);
        sb.append(']');
      }

      static void indent(StringBuilder sb, int indent, int level) {
        for (int i = 0; i < indent * level; i++) sb.append(' ');
      }

      static String escape(String s) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
          char c = s.charAt(i);
          switch (c) {
            case '"': out.append("\\\""); break;
            case '\\': out.append("\\\\"); break;
            case '\b': out.append("\\b"); break;
            case '\f': out.append("\\f"); break;
            case '\n': out.append("\\n"); break;
            case '\r': out.append("\\r"); break;
            case '\t': out.append("\\t"); break;
            default:
              if (c < 0x20) {
                out.append(String.format("\\u%04x", (int) c));
              } else {
                out.append(c);
              }
          }
        }
        return out.toString();
      }

      static String numberToString(Number n) {
        if (n instanceof Double || n instanceof Float) {
          double d = n.doubleValue();
          if (Double.isNaN(d) || Double.isInfinite(d)) return "null";
          String s = Double.toString(d);
          if (s.endsWith(".0")) s = s.substring(0, s.length() - 2);
          return s;
        }
        return String.valueOf(n);
      }
    }
  }
}
