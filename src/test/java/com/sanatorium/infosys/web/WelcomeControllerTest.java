package com.sanatorium.infosys.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class WelcomeControllerTest {

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new WelcomeController())
                .setViewResolvers(TestViews.noop())
                .build();
    }

    @Test
    void root_redirectsToWelcome() throws Exception {
        mvc.perform(get("/")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/welcome"));
    }

    @Test
    void welcome_returnsView() throws Exception {
        mvc.perform(get("/welcome")).andExpect(status().isOk()).andExpect(view().name("welcome"));
    }

    @Test
    void author_returnsView() throws Exception {
        mvc.perform(get("/author")).andExpect(status().isOk()).andExpect(view().name("author"));
    }
}

