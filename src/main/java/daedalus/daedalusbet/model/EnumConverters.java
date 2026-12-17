package daedalus.daedalusbet.model;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

public class EnumConverters {

    abstract static class Lowercase<E extends Enum<E>> implements AttributeConverter<E, String> {
        private final Class<E> type;

        Lowercase(Class<E> type) { this.type = type; }

        @Override
        public String convertToDatabaseColumn(E value) {
            return value == null ? null : value.name().toLowerCase();
        }

        @Override
        public E convertToEntityAttribute(String value) {
            return value == null ? null : Enum.valueOf(type, value.toUpperCase());
        }
    }

    @Converter(autoApply = true)
    public static class BetStatusConverter extends Lowercase<BetStatus> {
        public BetStatusConverter() { super(BetStatus.class); }
    }

    @Converter(autoApply = true)
    public static class OptionResultConverter extends Lowercase<OptionResult> {
        public OptionResultConverter() { super(OptionResult.class); }
    }

    @Converter(autoApply = true)
    public static class MarketStatusConverter extends Lowercase<MarketStatus> {
        public MarketStatusConverter() { super(MarketStatus.class); }
    }

    @Converter(autoApply = true)
    public static class EventStatusConverter extends Lowercase<EventStatus> {
        public EventStatusConverter() { super(EventStatus.class); }
    }

    @Converter(autoApply = true)
    public static class TransactionTypeConverter extends Lowercase<TransactionType> {
        public TransactionTypeConverter() { super(TransactionType.class); }
    }

    @Converter(autoApply = true)
    public static class EmployeeRoleConverter extends Lowercase<EmployeeRole> {
        public EmployeeRoleConverter() { super(EmployeeRole.class); }
    }

    @Converter(autoApply = true)
    public static class DisputeStatusConverter extends Lowercase<DisputeStatus> {
        public DisputeStatusConverter() { super(DisputeStatus.class); }
    }

    @Converter(autoApply = true)
    public static class PositionConverter implements AttributeConverter<Position, String> {

        @Override
        public String convertToDatabaseColumn(Position position) {
            return position == null ? null : position.getLabel();
        }

        @Override
        public Position convertToEntityAttribute(String value) {
            return value == null ? null : Position.valueOf(value.toUpperCase().replace(' ', '_'));
        }
    }
}
