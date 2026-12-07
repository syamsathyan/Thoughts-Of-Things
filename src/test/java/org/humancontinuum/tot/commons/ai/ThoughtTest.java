package org.humancontinuum.tot.commons.ai;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class ThoughtTest {

    @Test
    public void newThoughtHasRankOneAndNoParent() {
        Thought t = new Thought("apple");
        assertEquals(1, t.rank);
        assertNull(t.parent);
        assertEquals("apple", t.getThought());
        assertEquals("[thought:apple]", t.toString());
    }

    @Test
    public void linkPlainThoughtAddsUnknownRelationAndNoBackPressure() {
        Thought parent = new Thought("apple");
        boolean backPressure = parent.linkThought("red", new String[]{"apple", "red"}, 1);
        assertFalse(backPressure);
        Relation r = parent.children.get("unknown");
        assertNotNull(r);
        assertEquals("red", r.thought.getThought());
        assertSame(parent, r.thought.parent);
    }

    @Test
    public void linkRelationWordConsumesNextWordAndSignalsBackPressure() {
        if (!ThoughtFactory.relations.contains("is")) {
            ThoughtFactory.relations.add("is");
        }
        Thought parent = new Thought("apple");
        boolean backPressure = parent.linkThought("is", new String[]{"apple", "is", "red"}, 1);
        assertTrue(backPressure);
        Relation r = parent.children.get("is");
        assertNotNull(r);
        assertEquals("red", r.thought.getThought());
    }

    @Test
    public void firstChildRankEqualsParentRank() {
        Thought parent = new Thought("a");
        parent.linkThought("b", new String[]{"a", "b"}, 1);
        assertEquals(1, parent.children.get("unknown").thought.rank);
    }

    @Test
    public void relationToStringIncludesRelationAndThought() {
        Relation r = new Relation("is", new Thought("red"));
        assertEquals("[relation:is,[thought:red]]", r.toString());
    }

    @Test
    public void compareToReturnsZeroForNonThought() {
        assertEquals(0, new Thought("a").compareTo("not a thought"));
    }
}
