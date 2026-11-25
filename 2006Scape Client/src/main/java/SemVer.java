/**
 * Semantic Versioning 2.0.0 parser, comparator, and constraint matcher.
 * Supports formats like "1.2.3", "v1.2.3", "1.2" (normalized to 1.2.0),
 * and pre-release/build suffixes ("1.2.3-alpha.1+001").
 */
public final class SemVer implements Comparable<SemVer> {

    public final int major;
    public final int minor;
    public final int patch;
    public final String preRelease;

    public SemVer(int major, int minor, int patch, String preRelease) {
        this.major = Math.max(0, major);
        this.minor = Math.max(0, minor);
        this.patch = Math.max(0, patch);
        this.preRelease = (preRelease != null && !preRelease.isEmpty()) ? preRelease : "";
    }

    public SemVer(int major, int minor, int patch) {
        this(major, minor, patch, "");
    }

    public static SemVer parse(String raw) {
        if (raw == null) return new SemVer(0, 0, 0);
        String s = raw.trim();
        if (s.startsWith("v") || s.startsWith("V")) {
            s = s.substring(1).trim();
        }
        int plusIdx = s.indexOf('+');
        if (plusIdx >= 0) {
            s = s.substring(0, plusIdx);
        }
        String pre = "";
        int dashIdx = s.indexOf('-');
        if (dashIdx >= 0) {
            pre = s.substring(dashIdx + 1).trim();
            s = s.substring(0, dashIdx);
        }
        String[] parts = s.split("\\.");
        int maj = parts.length > 0 ? parseIntSafe(parts[0]) : 0;
        int min = parts.length > 1 ? parseIntSafe(parts[1]) : 0;
        int pat = parts.length > 2 ? parseIntSafe(parts[2]) : 0;
        return new SemVer(maj, min, pat, pre);
    }

    private static int parseIntSafe(String part) {
        try {
            return Integer.parseInt(part.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public boolean isNewerThan(SemVer other) {
        return other == null || compareTo(other) > 0;
    }

    public boolean satisfies(String constraint) {
        if (constraint == null || constraint.trim().isEmpty()) return true;
        String c = constraint.trim();
        if (c.startsWith(">=")) {
            return compareTo(parse(c.substring(2))) >= 0;
        }
        if (c.startsWith("<=")) {
            return compareTo(parse(c.substring(2))) <= 0;
        }
        if (c.startsWith(">")) {
            return compareTo(parse(c.substring(1))) > 0;
        }
        if (c.startsWith("<")) {
            return compareTo(parse(c.substring(1))) < 0;
        }
        if (c.startsWith("^")) {
            SemVer base = parse(c.substring(1));
            if (compareTo(base) < 0) return false;
            if (base.major > 0) {
                return compareTo(new SemVer(base.major + 1, 0, 0)) < 0;
            }
            if (base.minor > 0) {
                return compareTo(new SemVer(0, base.minor + 1, 0)) < 0;
            }
            return compareTo(new SemVer(0, 0, base.patch + 1)) < 0;
        }
        if (c.startsWith("~")) {
            SemVer base = parse(c.substring(1));
            return compareTo(base) >= 0
                    && compareTo(new SemVer(base.major, base.minor + 1, 0)) < 0;
        }
        if (c.startsWith("=")) {
            return compareTo(parse(c.substring(1))) == 0;
        }
        return compareTo(parse(c)) == 0;
    }

    @Override
    public int compareTo(SemVer other) {
        if (other == null) return 1;
        if (this.major != other.major) return Integer.compare(this.major, other.major);
        if (this.minor != other.minor) return Integer.compare(this.minor, other.minor);
        if (this.patch != other.patch) return Integer.compare(this.patch, other.patch);

        boolean thisPre = !this.preRelease.isEmpty();
        boolean otherPre = !other.preRelease.isEmpty();
        if (!thisPre && !otherPre) return 0;
        if (!thisPre) return 1;
        if (!otherPre) return -1;

        String[] a = this.preRelease.split("\\.");
        String[] b = other.preRelease.split("\\.");
        int len = Math.min(a.length, b.length);
        for (int i = 0; i < len; i++) {
            boolean aNum = isNumeric(a[i]);
            boolean bNum = isNumeric(b[i]);
            if (aNum && bNum) {
                int cmp = Integer.compare(Integer.parseInt(a[i]), Integer.parseInt(b[i]));
                if (cmp != 0) return cmp;
            } else if (aNum != bNum) {
                return aNum ? -1 : 1;
            } else {
                int cmp = a[i].compareTo(b[i]);
                if (cmp != 0) return cmp;
            }
        }
        return Integer.compare(a.length, b.length);
    }

    private static boolean isNumeric(String s) {
        if (s.isEmpty()) return false;
        for (int i = 0; i < s.length(); i++) {
            if (!Character.isDigit(s.charAt(i))) return false;
        }
        return true;
    }

    @Override
    public String toString() {
        String base = major + "." + minor + "." + patch;
        return preRelease.isEmpty() ? base : (base + "-" + preRelease);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof SemVer)) return false;
        return compareTo((SemVer) obj) == 0;
    }

    @Override
    public int hashCode() {
        return toString().hashCode();
    }
}
