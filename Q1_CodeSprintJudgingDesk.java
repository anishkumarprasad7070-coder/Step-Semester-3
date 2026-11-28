import java.io.PrintStream;
import java.util.*;

/*
 * Question 1: The Code Sprint Judging Desk
 *
 * Classes & relationships
 *   Hackathon 1 ---- * Team        (a hackathon has many teams)
 *   Team      1 ---- 2..4 Student  (a student belongs to one team per hackathon)
 *   Team      1 ---- 0..1 Project  (one submission per team)
 *   Project   1 ---- 0..1 Score    (three ratings: idea, execution, presentation)
 *   Team      * ---- 1 Track       (Track holds a ScoringRule -> polymorphic scoring)
 *   Judge scores projects through the Hackathon (which owns the state rule)
 *
 * Adding a new track = a new ScoringRule class; the workflow is untouched.
 * Hackathon state: OPEN -> JUDGING -> PUBLISHED. Published results are locked.
 */

interface ScoringRule {
    double finalScore(Score s);
}

class InnovationRule implements ScoringRule {
    public double finalScore(Score s) {
        return s.idea * 0.5 + s.execution * 0.3 + s.presentation * 0.2;
    }
}

class OpenRule implements ScoringRule {
    public double finalScore(Score s) {
        return (s.idea + s.execution + s.presentation) / 3.0;
    }
}

class Track {
    final String name;
    final ScoringRule rule;

    Track(String name, ScoringRule rule) {
        this.name = name;
        this.rule = rule;
    }
}

class Student {
    final String name;

    Student(String name) {
        this.name = name;
    }
}

class Score {
    int idea, execution, presentation;

    Score(int idea, int execution, int presentation) {
        check(idea);
        check(execution);
        check(presentation);
        this.idea = idea;
        this.execution = execution;
        this.presentation = presentation;
    }

    private static void check(int v) {
        if (v < 0 || v > 10) throw new IllegalArgumentException("Each rating must be between 0 and 10.");
    }
}

class Project {
    final String title;
    final Team team;
    Score score;

    Project(String title, Team team) {
        this.title = title;
        this.team = team;
    }
}

class Team {
    final String name;
    final Track track;
    final List<Student> members;
    Project project;

    Team(String name, Track track, List<Student> members) {
        this.name = name;
        this.track = track;
        this.members = members;
    }
}

class Judge {
    final String name;

    Judge(String name) {
        this.name = name;
    }

    double score(Hackathon h, String projectTitle, int idea, int execution, int presentation) {
        return h.recordScore(projectTitle, new Score(idea, execution, presentation));
    }

    double changeIdeaScore(Hackathon h, String projectTitle, int newIdea) {
        Score old = h.findProject(projectTitle).score;
        if (old == null) throw new IllegalStateException("No score recorded yet for '" + projectTitle + "'.");
        return h.recordScore(projectTitle, new Score(newIdea, old.execution, old.presentation));
    }
}

class Hackathon {
    enum State { OPEN, JUDGING, PUBLISHED }

    final String name;
    private State state = State.OPEN;
    private final Map<String, Team> teams = new LinkedHashMap<>();
    private final Set<String> registeredStudents = new HashSet<>();

    Hackathon(String name) {
        this.name = name;
    }

    Team register(String teamName, List<String> memberNames, Track track) {
        if (state != State.OPEN) throw new IllegalStateException("Registration is closed.");
        if (memberNames.size() < 2 || memberNames.size() > 4)
            throw new IllegalArgumentException("A team must have 2 to 4 members.");
        if (teams.containsKey(teamName))
            throw new IllegalArgumentException("Team name '" + teamName + "' is already taken.");
        Set<String> seen = new HashSet<>();
        for (String m : memberNames) {
            if (!seen.add(m) || registeredStudents.contains(m))
                throw new IllegalArgumentException(m + " is already in a team.");
        }
        List<Student> members = new ArrayList<>();
        for (String m : memberNames) members.add(new Student(m));
        registeredStudents.addAll(memberNames);
        Team t = new Team(teamName, track, members);
        teams.put(teamName, t);
        return t;
    }

    Project submit(String teamName, String title) {
        Team t = teams.get(teamName);
        if (t == null) throw new IllegalArgumentException("Unknown team " + teamName + ".");
        if (state != State.OPEN) throw new IllegalStateException("Submissions are closed.");
        if (t.project != null) throw new IllegalStateException(teamName + " has already submitted a project.");
        t.project = new Project(title, t);
        return t.project;
    }

    Project findProject(String title) {
        for (Team t : teams.values())
            if (t.project != null && t.project.title.equals(title)) return t.project;
        throw new IllegalArgumentException("Unknown project '" + title + "'.");
    }

    double recordScore(String title, Score s) {
        if (state == State.PUBLISHED) throw new IllegalStateException("Results have already been published.");
        Project p = findProject(title);
        if (state == State.OPEN) state = State.JUDGING;
        p.score = s;
        return p.team.track.rule.finalScore(s);
    }

    void publish() {
        if (state == State.PUBLISHED) throw new IllegalStateException("Results have already been published.");
        state = State.PUBLISHED;
    }
}

public class Q1_CodeSprintJudgingDesk {
    public static void main(String[] args) {
        System.setOut(new PrintStream(System.out, true, java.nio.charset.StandardCharsets.UTF_8));
        Hackathon h = new Hackathon("Code Sprint");
        Track innovation = new Track("Innovation", new InnovationRule());
        Track open = new Track("Open", new OpenRule());
        Judge judge = new Judge("Judge 1");

        try {
            h.register("ByteBusters", Arrays.asList("Asha", "Ravi", "Neha"), innovation);
            System.out.println("Team ByteBusters registered (3 members, Innovation track).");
        } catch (RuntimeException e) {
            System.out.println("Registration failed: " + e.getMessage());
        }
        try {
            h.register("SoloCoder", Arrays.asList("Kiran"), open);
            System.out.println("Team SoloCoder registered (1 members, Open track).");
        } catch (RuntimeException e) {
            System.out.println("Registration failed: " + e.getMessage());
        }
        try {
            h.submit("ByteBusters", "SmartAttend");
            System.out.println("Project 'SmartAttend' submitted by ByteBusters.");
        } catch (RuntimeException e) {
            System.out.println("Submission failed: " + e.getMessage());
        }
        try {
            double f = judge.score(h, "SmartAttend", 8, 7, 9);
            System.out.println("Score recorded for 'SmartAttend'.");
            System.out.printf(Locale.US, "Final score: %.2f%n", f);
        } catch (RuntimeException e) {
            System.out.println("Scoring failed: " + e.getMessage());
        }
        h.publish();
        System.out.println("Results published.");
        try {
            judge.changeIdeaScore(h, "SmartAttend", 10);
        } catch (RuntimeException e) {
            System.out.println("Rescore rejected: " + e.getMessage());
        }
    }
}
