package ape.chamber.cli.conversation;

import ape.chamber.cli.util.OutputFormatter;
import ape.chamber.conversation.ConversationPoller;
import ape.chamber.conversation.ConversationSnapshot;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;

@Command(name = "poll", description = "Poll a conversation URL and print the snapshot", mixinStandardHelpOptions = true)
public class ConvoPollCommand implements Runnable {

    @ParentCommand
    private ConversationCommand parent;

    @Parameters(index = "0", description = "Conversation URL")
    private String url;

    @Option(names = "--agent-id", description = "Agent ID for the poll request", defaultValue = "cli")
    private String agentId;

    @Override
    public void run() {
        try {
            ConversationPoller poller = new ConversationPoller();
            ConversationSnapshot snapshot = poller.poll(url, agentId);

            OutputFormatter.printJson(snapshot);
        } catch (Exception e) {
            System.err.println("Error polling conversation: " + e.getMessage());
        }
    }
}
