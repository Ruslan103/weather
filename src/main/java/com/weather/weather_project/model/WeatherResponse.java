package com.weather.weather_project.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public record WeatherResponse(
        Weather weather,
        Temperature temperature,
        int visibility,
        Wind wind,
        long datetime,
        Sys sys,
        int timezone,
        String name,
        @JsonProperty("fetchedAt")
        long fetchedAt
) {

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Weather weather;
        private Temperature temperature;
        private int visibility;
        private Wind wind;
        private long datetime;
        private Sys sys;
        private int timezone;
        private String name;
        private long fetchedAt = System.currentTimeMillis();

        public Builder weather(Weather weather) {
            this.weather = weather;
            return this;
        }

        public Builder temperature(Temperature temperature) {
            this.temperature = temperature;
            return this;
        }

        public Builder visibility(int visibility) {
            this.visibility = visibility;
            return this;
        }

        public Builder wind(Wind wind) {
            this.wind = wind;
            return this;
        }

        public Builder datetime(long datetime) {
            this.datetime = datetime;
            return this;
        }

        public Builder sys(Sys sys) {
            this.sys = sys;
            return this;
        }

        public Builder timezone(int timezone) {
            this.timezone = timezone;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder fetchedAt(long fetchedAt) {
            this.fetchedAt = fetchedAt;
            return this;
        }

        public Builder fetchedAtNow() {
            this.fetchedAt = System.currentTimeMillis();
            return this;
        }

        public Builder datetimeNow() {
            this.datetime = System.currentTimeMillis() / 1000L;
            return this;
        }

        public WeatherResponse build() {
            return new WeatherResponse(
                    weather, temperature, visibility, wind, datetime,
                    sys, timezone, name, fetchedAt
            );
        }
    }
}