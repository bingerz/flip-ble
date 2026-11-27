package cn.bingerz.flipble.peripheral.command;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CommandStackTest {

    @Test
    public void ordersByPriorityThenMethodThenKey() {
        CommandStack stack = new CommandStack();
        Command low = new Command(Command.Priority.LOW, "AA:01", Command.Method.WRITE,
                "svc", "chr", new byte[]{1}, new Object());
        Command medWrite = new Command(Command.Priority.MEDIUM, "AA:02", Command.Method.WRITE,
                "svc", "chr", new byte[]{1}, new Object());
        Command medRead = new Command(Command.Priority.MEDIUM, "AA:02", Command.Method.READ,
                "svc", "chr", new Object());
        Command high = new Command(Command.Priority.HIGH, "AA:03", Command.Method.NOTIFY,
                "svc", "chr", new Object());

        stack.add(low);
        stack.add(medWrite);
        stack.add(medRead);
        stack.add(high);

        assertEquals(4, stack.size());
        assertTrue(stack.isContains(high));

        assertEquals(high, stack.poll());
        assertEquals(medRead, stack.poll());
        assertEquals(medWrite, stack.poll());
        assertEquals(low, stack.poll());
        assertNull(stack.poll());
    }

    @Test
    public void removeDeletesQueuedCommand() {
        CommandStack stack = new CommandStack();
        Command cmd = new Command(Command.Priority.HIGH, "AA:01", Command.Method.READ,
                "svc", "chr", new Object());
        stack.add(cmd);
        assertEquals(1, stack.size());

        stack.remove(cmd);
        assertEquals(0, stack.size());
        assertFalse(stack.isContains(cmd));
    }

    @Test
    public void commandCopiesDataDefensively() {
        byte[] src = new byte[]{0x01, 0x02};
        Command cmd = new Command(Command.Priority.HIGH, "AA:01", Command.Method.WRITE,
                "svc", "chr", src, new Object());
        src[0] = 0x7F;

        assertNotNull(cmd.getData());
        assertEquals(0x01, cmd.getData()[0]);
    }
}
