package mycraft.yuyears.neofavoriteitems.client.ui.control;

import java.util.List;
import java.util.function.Function;
import mycraft.yuyears.neofavoriteitems.client.ui.binding.NfiValueBinding;

public final class NfiCycleButton<T> {
    private final NfiValueBinding<T> binding;
    private final List<T> values;
    private final Function<T, String> messageFactory;
    private final NfiButton button;

    public NfiCycleButton(
        int x,
        int y,
        int width,
        int height,
        NfiValueBinding<T> binding,
        List<T> values,
        Function<T, String> messageFactory
    ) {
        if (values.isEmpty()) {
            throw new IllegalArgumentException("values must not be empty");
        }
        this.binding = binding;
        this.values = List.copyOf(values);
        this.messageFactory = messageFactory;
        this.button = new NfiButton(x, y, width, height, "", ignored -> selectNext());
        syncFromBinding();
    }

    public NfiButton widget() {
        return button;
    }

    public void syncFromBinding() {
        button.setMessage(messageFactory.apply(binding.get()));
        if (tooltipFactory != null) button.setTooltip((tooltipFactory.apply(binding.get())));
    }

    private Function<T, String> tooltipFactory;
    public void setTooltipFactory(Function<T, String> factory) { tooltipFactory = factory; syncFromBinding(); }

    private void selectNext() {
        int current = values.indexOf(binding.get());
        binding.set(values.get((current + 1) % values.size()));
        syncFromBinding();
    }
}
