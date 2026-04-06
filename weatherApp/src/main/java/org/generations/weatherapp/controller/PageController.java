package org.generations.weatherapp.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * MVC controller that serves the main HTML page.
 *
 * <p>This project has both a browser interface and a REST API. The browser page
 * itself is delivered by this controller, while the interactive weather lookup
 * happens later through JavaScript calls to the API controller.</p>
 *
 * <p>The class is intentionally small because its only responsibility is page
 * navigation, not business logic.</p>
 */
@Controller
public class PageController {

    /**
     * Returns the view name for the application's home page.
     *
     * <p>Spring MVC resolves the returned string to a template file. In this
     * project, returning {@code index} causes the framework to render the
     * {@code index.html} page from the templates folder.</p>
     *
     * @return logical Thymeleaf view name for the home page
     */
    @GetMapping("/")
    public String index() {
        return "index";
    }
}
