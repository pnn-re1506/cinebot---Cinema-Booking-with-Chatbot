package com.cinebot;

import static org.assertj.core.api.Assertions.assertThat;

import com.cinebot.booking.application.SeatInventory;
import com.cinebot.catalog.application.CatalogQueryService;
import com.cinebot.cinema.application.RoomLayoutService;
import com.cinebot.membership.application.MembershipService;
import com.cinebot.notification.application.NotificationService;
import com.cinebot.pricing.application.PricingService;
import com.cinebot.schedule.application.ScheduleQueryService;
import com.cinebot.schedule.application.ShowtimeOccupancy;
import com.cinebot.ticket.application.TicketService;
import com.cinebot.user.application.UserQueryService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;

/** Every port resolves to exactly one bean: the real implementation once it exists, otherwise its fallback. */
class PortWiringTest extends IntegrationTestBase {

    @Autowired
    private ApplicationContext context;

    @Test
    void everyPortHasABean() {
        List<Class<?>> ports = List.of(
                CatalogQueryService.class,
                RoomLayoutService.class,
                ScheduleQueryService.class,
                ShowtimeOccupancy.class,
                PricingService.class,
                SeatInventory.class,
                UserQueryService.class,
                TicketService.class,
                MembershipService.class,
                NotificationService.class);

        for (Class<?> port : ports) {
            assertThat(context.getBean(port)).as(port.getSimpleName()).isNotNull();
        }
    }
}
