import type { FlowGraphDto } from './api';
import graph from './examples/claims-sandbox.json';

export const EXAMPLE_AGENT_NAME = 'Claims Concierge - Sandbox';
export const EXAMPLE_WELCOME = 'Welcome to the Holos insurance sandbox. We use fictional claim data and do not contact an insurer or send messages. How can I help with your claim?';
export const EXAMPLE_GRAPH = graph as FlowGraphDto;
