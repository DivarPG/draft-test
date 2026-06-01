package HumanResourcesManagement;

public class TestUtils {
    public record History<T>(T previous, T current) {
        public static <T> History<T> of(T prev, T curr) {
            return new History<>(prev, curr);
        }

        public static <T> History<T> onlyCurrent(T curr) {
            return new History<>(null, curr);
        }

        public static <T> History<T> onlyPrevious(T prev) {
            return new History<>(prev, null);
        }

        public static <T> History<T> unchanged(T value) {
            return new History<>(value, value);
        }
    }
}
