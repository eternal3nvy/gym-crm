package com.epam.gym;

import com.epam.gym.config.AppConfig;
import com.epam.gym.filter.RestLoggingFilter;
import org.springframework.web.servlet.support.AbstractAnnotationConfigDispatcherServletInitializer;

// class needed to run web mvc as a war on external webserver. idk if it is needed for the task, but let it be for now.
public class GymWebApplicationInitializer extends AbstractAnnotationConfigDispatcherServletInitializer {

    @Override
    protected Class<?>[] getRootConfigClasses() {
        return new Class<?>[]{AppConfig.class};
    }

    @Override
    protected Class<?>[] getServletConfigClasses() {
        return null;
    }

    @Override
    protected String[] getServletMappings() {
        return new String[]{"/"};
    }

    @Override
    protected jakarta.servlet.Filter[] getServletFilters() {
        return new jakarta.servlet.Filter[]{new RestLoggingFilter()};
    }
}
