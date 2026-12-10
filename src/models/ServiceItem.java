package models;

import utils.Fmt;

// One row of the price list (services table).
public record ServiceItem(int id, String name, String category, double price) {
    @Override
    public String toString() { return name + "  (" + Fmt.money(price) + ")"; }
}
