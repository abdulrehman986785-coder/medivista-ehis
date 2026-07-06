package com.medivista.ehis.parser.fuzzsurface;

import com.medivista.ehis.common.binary.BinaryParseException;

/**
 * Evaluates clinical spreadsheet formula bytecode on a fixed-depth operand stack.
 */
public final class ClinicalFormulaEvalEngine {

    private static final int STACK_DEPTH = 4;

    public double evaluate(byte[] bytecode) throws BinaryParseException {
        if (bytecode == null || bytecode.length == 0) {
            throw new BinaryParseException("formula bytecode empty");
        }
        FormulaStackMachine machine = new FormulaStackMachine();
        int pc = 0;
        while (pc < bytecode.length) {
            int op = bytecode[pc++] & 0xFF;
            switch (op) {
                case 0x01 -> {
                    if (pc >= bytecode.length) {
                        throw new BinaryParseException("truncated push immediate");
                    }
                    machine.push(bytecode[pc++] & 0xFF);
                }
                case 0x02 -> {
                    if (pc >= bytecode.length) {
                        throw new BinaryParseException("truncated dup count");
                    }
                    machine.dupBlock((bytecode[pc++] & 0xFF) + 1);
                }
                case 0x03 -> machine.add();
                case 0x04 -> machine.mul();
                case (byte) 0xFF -> {
                    return machine.peek();
                }
                default -> throw new BinaryParseException("unknown formula opcode: " + op);
            }
        }
        throw new BinaryParseException("formula missing terminator");
    }

    private static final class FormulaStackMachine {
        private final double[] stack = new double[STACK_DEPTH];
        private int sp;

        void push(double value) {
            stack[sp++] = value;
        }

        void dupBlock(int count) {
            int base = sp - 1;
            for (int i = 0; i < count; i++) {
                push(stack[base]);
            }
        }

        void add() {
            double rhs = stack[--sp];
            double lhs = stack[--sp];
            push(lhs + rhs);
        }

        void mul() {
            double rhs = stack[--sp];
            double lhs = stack[--sp];
            push(lhs * rhs);
        }

        double peek() {
            return stack[sp - 1];
        }
    }
}
