package vn.edu.hcmus.helpdesk.ticket.application;

import java.util.List;

public record TicketSummaryDto(String summary, List<String> keyPoints, String nextAction) {}
