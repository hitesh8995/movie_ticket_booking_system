package com.example.moviebooking;

import java.math.BigDecimal;
import java.time.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile({"default","demo"})
class DemoCatalog implements CommandLineRunner {
    private final CatalogController catalog;
    DemoCatalog(CatalogController catalog) { this.catalog = catalog; }

    @Override
    @Transactional
    public void run(String... args) {
        if (!catalog.search("").isEmpty()) return;
        var titles = new String[]{"Lunar Drift","Neon Hours","A Summer Away","The Ascent","Afterglow"};
        var languages = new String[]{"English","Telugu","Hindi","English","Telugu"};
        var durations = new int[]{138,122,116,132,107};
        var screens = new String[]{"Prism Cinemas","Vista Multiplex","Arcade Cinemas"};
        var cities = new String[]{"Hyderabad","Hyderabad","Bengaluru"};
        ZoneId india = ZoneId.of("Asia/Kolkata");
        LocalDate today = LocalDate.now(india);
        for (int i=0; i<titles.length; i++) {
            var film = catalog.addMovie(new CatalogController.MovieInput(titles[i],languages[i],durations[i]));
            for (int j=0; j<screens.length; j++) {
                var hall = catalog.addTheatre(new CatalogController.TheatreInput(
                    screens[j] + " · Screen " + (i+1), cities[j], 48));
                for (int day=0; day<4; day++) {
                    for (int hour : new int[]{10,14,18,21}) {
                        Instant time = today.plusDays(day).atTime(hour,15*j).atZone(india).toInstant();
                        if (time.isAfter(Instant.now().plusSeconds(60))) {
                            catalog.schedule(new CatalogController.ShowInput(film.id,hall.id,time,
                                BigDecimal.valueOf(180 + 40*j)));
                        }
                    }
                }
            }
        }
    }
}
