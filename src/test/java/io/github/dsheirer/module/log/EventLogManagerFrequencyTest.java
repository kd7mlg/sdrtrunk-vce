/*
 * *****************************************************************************
 * Copyright (C) 2026 Dennis Sheirer
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 * *****************************************************************************
 */

package io.github.dsheirer.module.log;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.dsheirer.controller.channel.Channel;
import io.github.dsheirer.module.log.config.EventLogConfiguration;
import io.github.dsheirer.source.config.SourceConfigRemote;
import io.github.dsheirer.source.config.SourceConfigTuner;
import io.github.dsheirer.source.config.SourceConfigTunerMultipleFrequency;
import io.github.dsheirer.source.config.SourceConfiguration;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Event log files are named with the channel's frequency.  It must be the same frequency the recorders use, including
 * for control channels with a frequency list and traffic channels built from a site's frequency envelope, which both
 * use a multiple-frequency source and were previously logged as 0 Hz.
 */
class EventLogManagerFrequencyTest
{
    @Test
    void singleFrequencyChannelUsesItsFrequency()
    {
        SourceConfigTuner source = new SourceConfigTuner();
        source.setFrequency(851_012_500L);
        assertEquals(List.of(851_012_500L), loggedFrequencies(Channel.ChannelType.STANDARD, source));
    }

    @Test
    void controlChannelFrequencyListUsesFirstFrequency()
    {
        SourceConfigTunerMultipleFrequency source = new SourceConfigTunerMultipleFrequency();
        source.setFrequencies(new ArrayList<>(List.of(772_606_250L, 773_356_250L, 774_106_250L)));
        assertEquals(List.of(772_606_250L), loggedFrequencies(Channel.ChannelType.STANDARD, source));
    }

    @Test
    void envelopeTrafficChannelUsesItsGrantedFrequency()
    {
        SourceConfigTunerMultipleFrequency source = new SourceConfigTunerMultipleFrequency();
        source.setFrequencies(new ArrayList<>(List.of(859_062_500L)));
        assertEquals(List.of(859_062_500L), loggedFrequencies(Channel.ChannelType.TRAFFIC, source));
    }

    @Test
    void frequencyListSkipsUnsetEntries()
    {
        SourceConfigTunerMultipleFrequency source = new SourceConfigTunerMultipleFrequency();
        source.setFrequencies(new ArrayList<>(List.of(0L, 769_856_250L)));
        assertEquals(List.of(769_856_250L), loggedFrequencies(Channel.ChannelType.STANDARD, source));
    }

    @Test
    void emptyFrequencyListIsZero()
    {
        SourceConfigTunerMultipleFrequency source = new SourceConfigTunerMultipleFrequency();
        source.setFrequencies(new ArrayList<>());
        assertEquals(List.of(0L), loggedFrequencies(Channel.ChannelType.STANDARD, source));
    }

    @Test
    void remoteChannelUsesRemoteFrequency()
    {
        SourceConfigRemote source = new SourceConfigRemote();
        source.setFrequency(460_025_000L);
        assertEquals(List.of(460_025_000L), loggedFrequencies(Channel.ChannelType.STANDARD, source));
    }

    @Test
    void channelWithoutSourceIsZero()
    {
        assertEquals(List.of(0L), loggedFrequencies(Channel.ChannelType.STANDARD, null));
    }

    private static List<Long> loggedFrequencies(Channel.ChannelType channelType, SourceConfiguration source)
    {
        Channel channel = new Channel("Frequency Label", channelType);
        if(source != null)
        {
            channel.setSourceConfiguration(source);
        }
        EventLogConfiguration configuration = new EventLogConfiguration();
        configuration.addLogger(channelType == Channel.ChannelType.TRAFFIC ? EventLogType.TRAFFIC_CALL_EVENT :
            EventLogType.CALL_EVENT);
        channel.setEventLogConfiguration(configuration);

        CapturingEventLogManager manager = new CapturingEventLogManager();
        manager.getLoggers(channel);
        return manager.getFrequencies();
    }

    private static class CapturingEventLogManager extends EventLogManager
    {
        private final List<Long> mFrequencies = new ArrayList<>();

        private CapturingEventLogManager()
        {
            super(null, null);
        }

        @Override
        public EventLogger getLogger(EventLogType eventLogType, String prefix, long frequency)
        {
            mFrequencies.add(frequency);
            return new TestEventLogger();
        }

        private List<Long> getFrequencies()
        {
            return List.copyOf(mFrequencies);
        }
    }

    private static class TestEventLogger extends EventLogger
    {
        private TestEventLogger()
        {
            super(Path.of("."), "frequency-label.log", 0);
        }

        @Override
        public String getHeader()
        {
            return "";
        }

        @Override
        public void reset()
        {
        }
    }
}
