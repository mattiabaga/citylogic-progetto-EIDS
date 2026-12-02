@Test
void newCityInitializes20x20EmptyGridAndDefaultCityState() {
    City city = new City();

    // AC1: griglia 20x20
    CityGrid grid = city.getCityGrid();
    assertNotNull(grid);
    assertEquals(CityGrid.DEFAULT_WIDTH, grid.getWidth());
    assertEquals(CityGrid.DEFAULT_HEIGHT, grid.getHeight());

    // AC2: tutte le celle sono inizialmente vuote
    for (int x = 0; x < grid.getWidth(); x++) {
        for (int y = 0; y < grid.getHeight(); y++) {
            assertTrue(grid.getCell(x, y).isEmpty());
        }
    }

    // AC3: valori iniziali di default dello stato città
    assertEquals(City.DEFAULT_BUDGET, city.getBudget(), 0.0001);
    assertEquals(City.DEFAULT_TICK, city.getTick());
    assertNotNull(city.getPolicyManager());

    CityState state = city.getCityState();
    assertNotNull(state);
    assertEquals(CityState.DEFAULT_POPULATION, state.getPopulation());
    assertEquals(CityState.DEFAULT_HAPPINESS, state.getHappiness(), 0.0001);
    assertEquals(CityState.DEFAULT_POLLUTION, state.getPollution(), 0.0001);
    assertEquals(CityState.DEFAULT_ECONOMY, state.getEconomy(), 0.0001);
    assertEquals(CityState.DEFAULT_POWER_SUPPLY, state.getPowerSupply(), 0.0001);
    assertEquals(CityState.DEFAULT_POWER_DEMAND, state.getPowerDemand(), 0.0001);
}