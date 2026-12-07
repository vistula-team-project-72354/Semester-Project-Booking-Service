package pl.vistula.booking.api;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/info")
public class InfoController {

    private final String appName;
    private final String version;

    public InfoController(@Value("${spring.application.name}") String appName,
                          @Value("${app.version}") String version) {
        this.appName = appName;
        this.version = version;
    }

    @GetMapping
    public AppInfo info() {
        return new AppInfo(
                appName,
                version,
                "72354",
                "71661",
                "Team Project - IT, Vistula",
                "Booking requests with slot availability and a reviewed status workflow");
    }
}
