/*
 * Copyright 2010 -2025 James Pether Sörling
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 *	$Id$
 *  $HeadURL$
*/

package com.hack23.cia.testfoundation;

import java.lang.reflect.InvocationTargetException;
import java.util.List;

import com.openpojo.business.identity.IdentityFactory;
import com.openpojo.business.identity.IdentityHandler;
import com.openpojo.log.LoggerFactory;
import com.openpojo.random.RandomFactory;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoClassFilter;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.PojoParameter;
import com.openpojo.reflection.filters.FilterPackageInfo;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.affirm.Affirm;
import com.openpojo.validation.rule.Rule;
import com.openpojo.validation.rule.impl.EqualsAndHashCodeMatchRule;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.rule.impl.SetterMustExistRule;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import com.openpojo.validation.utils.ValidationHelper;

/**
 * The Class AbstractUnitTest.
 */
public abstract class AbstractUnitTest extends AbstractTest {

	private static final FilterPackageInfo FilterPackageInfo = new FilterPackageInfo();

	/**
	 * Instantiates a new abstract unit test.
	 */
	protected AbstractUnitTest() {
		super();
	}

	/**
	 * Check all classes in package.
	 *
	 * @param string the string
	 * @return true, if successful
	 */
	protected static final boolean checkAllClassesInPackage(final String string) {
		final List<PojoClass> pojoClassesRecursively = PojoClassFactory.getPojoClassesRecursively(string,
				new FilterTestClasses());
		final List<PojoClass> enumClassesRecursively = PojoClassFactory.getPojoClassesRecursively(string,
				new FilterNonEnumClasses());
		Affirm.affirmFalse("No classes were validated.",
				pojoClassesRecursively.isEmpty() && enumClassesRecursively.isEmpty());

		if (!pojoClassesRecursively.isEmpty()) {
			final Validator validator = ValidatorBuilder.create().with(new SetterMustExistRule(), new GetterMustExistRule())
					.with(new SetterTester(), new GetterTester()).with(new InvokeToStringTester())
					.with(new InvokeHashcodeTester()).with(new DummyEqualsTester()).with(new WithTester())
					.with(new ObjectFactoryTester()).with(new EqualsAndHashCodeMatchRule()).build();
			validator.validate(pojoClassesRecursively);
		}

		if (!enumClassesRecursively.isEmpty()) {
			final Validator enumValidator = ValidatorBuilder.create().with(new EnumTester()).build();
			enumValidator.validate(enumClassesRecursively);
		}

		return true;
	}

	/**
	 * Check all dto classes in package.
	 *
	 * @param string the string
	 * @return true, if successful
	 */
	protected static final boolean checkAllDtoClassesInPackage(final String string) {

		final List<PojoClass> pojoClassesRecursively = PojoClassFactory.getPojoClassesRecursively(string,
				new FilterTestClasses());
		Affirm.affirmFalse("No classes were validated.", pojoClassesRecursively.isEmpty());

		final Validator validator = ValidatorBuilder.create().with(new GetterMustExistRule()).with(new GetterTester())
				.with(new EqualsAndHashCodeMatchRule()).with(new InvokeToStringTester())
				.with(new InvokeHashcodeTester()).with(new DummyEqualsTester()).with(new WithTester()).build();
		validator.validate(pojoClassesRecursively);
		return true;
	}

	/**
	 * The Class InvokeToStringTester.
	 */
	private static class InvokeToStringTester implements Tester {
		@Override
		public void run(final PojoClass pojoClass) {
			final Object instance = RandomFactory.getRandomValue(pojoClass.getClazz());
			Affirm.affirmNotNull("toStringFailure", instance.toString());
		}
	}

	/**
	 * The Class InvokeHashcodeTester.
	 */
	private static class InvokeHashcodeTester implements Tester {
		@Override
		public void run(final PojoClass pojoClass) {
			final Object instance = RandomFactory.getRandomValue(pojoClass.getClazz());
			Affirm.affirmFalse("hashCodeFailure", 0 == instance.hashCode());
		}
	}

	/**
	 * The Class DummyEqualsTester.
	 */
	private static class DummyEqualsTester implements Tester {
		@Override
		public void run(final PojoClass pojoClass) {
			final Object instance = randomValues(pojoClass);

			Affirm.affirmFalse("EqualsCompareNullFailure", instance.equals(null));
			Affirm.affirmFalse("EqualsCompareWrongClassFailure", "WrongClass".equals(instance));
			Affirm.affirmTrue("EqualsCompareSelfFailure", instance.equals(instance));

			final Object instance2 = randomValues(pojoClass);

			instance.equals(instance2);
		}

		private static Object randomValues(final PojoClass pojoClass) {
			final Object instance = RandomFactory.getRandomValue(pojoClass.getClazz());
			randomValues(instance, pojoClass);

			return instance;
		}

		private static void randomValues(final Object instance, final PojoClass pojoClass) {
			if (pojoClass == null) {
				return;
			}

			for (final PojoField fieldEntry : pojoClass.getPojoFields()) {
				if (fieldEntry.hasSetter()) {
					fieldEntry.invokeSetter(instance, RandomFactory.getRandomValue(fieldEntry));
				}
			}
			randomValues(instance, pojoClass.getSuperClass());
		}
	}

	/**
	 * The Class WithTester.
	 */
	private static class WithTester implements Tester {

		@Override
		public void run(final PojoClass pojoClass) {
			final Object classInstance = ValidationHelper.getBasicInstance(pojoClass);
			for (final PojoField fieldEntry : pojoClass.getPojoFields()) {

				if (fieldEntry.hasSetter()) {
					final String name = fieldEntry.getName();

					final List<PojoMethod> methods = pojoClass.getPojoMethods();

					for (final PojoMethod pojoMethod : methods) {
						if (("with" + name).equalsIgnoreCase(pojoMethod.getName())) {

							final Object value = RandomFactory.getRandomValue(fieldEntry);

							try (SameInstanceIdentityHandler identityHandler = new SameInstanceIdentityHandler(value)) {
								IdentityFactory.registerIdentityHandler(identityHandler);
								LoggerFactory.getLogger(this.getClass()).debug("Testing Field [{0}] with value [{1}]",
										fieldEntry, safeToString(value));

								pojoMethod.invoke(classInstance, value);

								Affirm.affirmEquals("With test failed, non equal value for field=[" + fieldEntry + "]",
										value, fieldEntry.get(classInstance));
							}
						}
					}
				}
			}
		}
	}

	private static class SameInstanceIdentityHandler implements IdentityHandler, AutoCloseable {

		private final Object instance;

		SameInstanceIdentityHandler(final Object instance) {
			this.instance = instance;
		}

		@Override
		public int generateHashCode(final Object object) {
			return System.identityHashCode(object);
		}

		@Override
		public boolean areEqual(final Object first, final Object second) {
			return first == second;
		}

		@Override
		public String toString(final Object object) {
			throw new UnsupportedOperationException();
		}

		@Override
		public void validate(final Object object) {
		}

		@Override
		public boolean handlerFor(final Object object) {
			return instance == object;
		}

		@Override
		public void close() {
			IdentityFactory.unregisterIdentityHandler(this);
		}
	}

	private static String safeToString(final Object object) {
		try {
			return String.valueOf(object);
		} catch (final Exception e) {
			return "Error invoking toString: '" + e + "'";
		}
	}

	/**
	 * The Class ObjectFactoryTester.
	 */
	private static class ObjectFactoryTester implements Tester {
		@Override
		public void run(final PojoClass pojoClass) {
			final Object classInstance = ValidationHelper.getBasicInstance(pojoClass);

			if (classInstance.getClass().getSimpleName().startsWith("ObjectFactory")) {
				final List<PojoMethod> methods = pojoClass.getPojoMethods();

				for (final PojoMethod pojoMethod : methods) {
					if (pojoMethod.getPojoParameters().isEmpty()) {
						pojoMethod.invoke(classInstance);
					} else {
						final PojoParameter pojoParameter = pojoMethod.getPojoParameters().get(0);

						try {
							pojoMethod.invoke(classInstance,pojoParameter.getType().getDeclaredConstructor().newInstance());
						} catch (InstantiationException | IllegalAccessException | IllegalArgumentException | InvocationTargetException | NoSuchMethodException | SecurityException e) {
							LoggerFactory.getLogger(this.getClass()).error("Not Expected exception [{0}]", e);
						}
					}
				}
			}
		}
	}

	/**
	 * The Class EnumTester.
	 */
	private static class EnumTester implements Rule {

		@Override
		public void evaluate(final PojoClass pojoClass) {
			if (pojoClass.isEnum()) {

				final Object[] enumConstants = pojoClass.getClazz().getEnumConstants();

				final PojoMethod valueMethod = findMethod(pojoClass, "value");
				final PojoMethod fromValueMethod = findMethod(pojoClass, "fromValue");
				if (valueMethod != null && fromValueMethod != null) {
					for (final Object object : enumConstants) {
						fromValueMethod.invoke(object, valueMethod.invoke(object));
					}

					try {
						fromValueMethod.invoke(enumConstants[0], "NoValidEnumStringValue");
					} catch (final RuntimeException e) {
						LoggerFactory.getLogger(this.getClass()).debug("Expected exception [{0}]", e);
					}
				}
			}
		}

		private static PojoMethod findMethod(final PojoClass pojoClass, final String name) {
			final List<PojoMethod> methods = pojoClass.getPojoMethods();

			for (final PojoMethod pojoMethod : methods) {
				if (name.equalsIgnoreCase(pojoMethod.getName())) {
					return pojoMethod;
				}
			}
			return null;
		}

	}


	/**
	 * The Class FilterTestClasses.
	 */
	private static class FilterTestClasses implements PojoClassFilter {
		@Override
		public boolean include(final PojoClass pojoClass) {
			return (!pojoClass.getSourcePath().contains("/test-classes/") && !pojoClass.getClazz().getName().contains("_") && !pojoClass.isEnum() && !pojoClass.isAbstract())
					&& FilterPackageInfo.include(pojoClass);
		}
	}

	/**
	 * The Class FilterNonEnumClasses.
	 */
	private static class FilterNonEnumClasses implements PojoClassFilter {
		@Override
		public boolean include(final PojoClass pojoClass) {
			return pojoClass.isEnum() && FilterPackageInfo.include(pojoClass);
		}
	}

}