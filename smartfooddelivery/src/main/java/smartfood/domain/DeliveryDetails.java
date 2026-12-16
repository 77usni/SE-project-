package smartfood.domain;

/** Validates the destination against the restaurant at order creation. */
public final class DeliveryDetails {
    private final Restaurant restaurant;
    private final String zone;

    public DeliveryDetails(Restaurant restaurant, String address, String zone) {
        if (restaurant == null || zone == null || zone.trim().isEmpty()) {
            throw new IllegalArgumentException("Restaurant and zone are required");
        }
        if (address == null || address.chars().anyMatch(Character::isISOControl)
                || address.codePoints().noneMatch(Character::isLetterOrDigit)) {
            throw new IllegalArgumentException("Invalid delivery address");
        }
        this.restaurant = restaurant;
        this.zone = zone.trim();
    }

    void validateFor(Restaurant source) {
        if (source != restaurant) {
            throw new IllegalArgumentException("Order item belongs to another restaurant");
        }
        String allowed = source.getDeliveryZone();
        if (allowed == null || !zone.equalsIgnoreCase(allowed.trim())) {
            throw new IllegalArgumentException("Outside delivery zone");
        }
    }
}
