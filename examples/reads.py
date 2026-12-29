from braket.circuits import Circuit

c = Circuit()
c.h(0)
c.cnot(0, 1)
c.measure([0, 1])
